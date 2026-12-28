"""ChatGPT MCP tools for Minecraft AI Connector.

Development server only: binds to localhost by default. Do not expose this
endpoint publicly until authentication and deployment hardening are configured.
"""
from __future__ import annotations

import ipaddress
import json
import os
import socket
import struct
from typing import Literal
from urllib.parse import urlparse

import httpx
from mcp.server import MCPServer

BACKEND_URL = os.environ.get(
    "MINECRAFT_AI_BACKEND_URL", "http://127.0.0.1:8000"
).rstrip("/")
ALLOW_PRIVATE = os.environ.get(
    "MINECRAFT_ALLOW_PRIVATE_SERVERS", "false"
).lower() in {"1", "true", "yes"}

mcp = MCPServer("Minecraft AI Connector")


def _varint(value: int) -> bytes:
    value &= 0xFFFFFFFF
    output = bytearray()
    while True:
        part = value & 0x7F
        value >>= 7
        if value:
            part |= 0x80
        output.append(part)
        if not value:
            return bytes(output)


def _read_varint(sock: socket.socket) -> int:
    result = 0
    for index in range(5):
        raw = sock.recv(1)
        if not raw:
            raise ConnectionError("Server closed the connection during status response")
        value = raw[0]
        result |= (value & 0x7F) << (7 * index)
        if not value & 0x80:
            return result
    raise ValueError("Invalid Minecraft VarInt")


def _read_exact(sock: socket.socket, length: int) -> bytes:
    if length < 0 or length > 1_048_576:
        raise ValueError("Minecraft status packet size is outside the allowed limit")
    chunks = bytearray()
    while len(chunks) < length:
        chunk = sock.recv(length - len(chunks))
        if not chunk:
            raise ConnectionError("Server closed the connection during status response")
        chunks.extend(chunk)
    return bytes(chunks)


def _server_status(host: str, port: int) -> dict:
    host = host.strip()
    if (
        not host
        or len(host) > 253
        or any(char.isspace() for char in host)
        or "://" in host
        or "/" in host
        or "\\\\" in host
    ):
        raise ValueError("Enter a hostname or IP address only, without a URL or path")
    if not 1 <= port <= 65535:
        raise ValueError("Port must be between 1 and 65535")

    lookup_host = host[1:-1] if host.startswith("[") and host.endswith("]") else host
    addresses = socket.getaddrinfo(
        lookup_host, port, type=socket.SOCK_STREAM
    )
    if not addresses:
        raise OSError("The server hostname did not resolve")

    last_error: Exception | None = None
    for family, socktype, proto, _canonname, sockaddr in addresses:
        address = ipaddress.ip_address(sockaddr[0].split("%", 1)[0])
        if not ALLOW_PRIVATE and not address.is_global:
            raise PermissionError(
                "Private/LAN server addresses are disabled. Set "
                "MINECRAFT_ALLOW_PRIVATE_SERVERS=true on your trusted local server."
            )
        connection = socket.socket(family, socktype, proto)
        connection.settimeout(6)
        try:
            connection.connect(sockaddr)
            host_bytes = lookup_host.encode("utf-8")
            handshake_data = (
                _varint(0)
                + _varint(-1)
                + _varint(len(host_bytes))
                + host_bytes
                + struct.pack(">H", port)
                + _varint(1)
            )
            connection.sendall(_varint(len(handshake_data)) + handshake_data)
            connection.sendall(b"\\x01\\x00")

            packet_length = _read_varint(connection)
            packet = _read_exact(connection, packet_length)
            packet_id, offset = _decode_varint(packet, 0)
            if packet_id != 0:
                raise ValueError("Unexpected Minecraft status packet")
            json_length, offset = _decode_varint(packet, offset)
            if json_length > 1_000_000 or offset + json_length > len(packet):
                raise ValueError("Invalid Minecraft status JSON length")
            status = json.loads(packet[offset:offset + json_length].decode("utf-8"))
            version = status.get("version", {})
            players = status.get("players", {})
            return {
                "online": True,
                "host": host,
                "port": port,
                "version": version.get("name"),
                "protocol": version.get("protocol"),
                "players_online": players.get("online"),
                "players_max": players.get("max"),
                "description": status.get("description"),
            }
        except Exception as exc:
            last_error = exc
        finally:
            connection.close()

    raise OSError(f"Could not read Minecraft server status: {last_error}")


def _decode_varint(data: bytes, offset: int) -> tuple[int, int]:
    result = 0
    for index in range(5):
        if offset >= len(data):
            raise ValueError("Truncated Minecraft VarInt")
        value = data[offset]
        offset += 1
        result |= (value & 0x7F) << (7 * index)
        if not value & 0x80:
            return result, offset
    raise ValueError("Invalid Minecraft VarInt")


@mcp.tool()
async def connector_status() -> dict:
    """Check whether the Minecraft AI Connector backend is reachable."""
    try:
        async with httpx.AsyncClient(timeout=5) as client:
            response = await client.get(f"{BACKEND_URL}/health")
            response.raise_for_status()
            return response.json()
    except httpx.HTTPError:
        return {
            "status": "unavailable",
            "message": "Start the Minecraft AI Connector backend and try again.",
        }


@mcp.tool()
async def ask_minecraft_ai(
    message: str,
    provider: Literal["openai", "local"] = "openai",
    model: str | None = None,
) -> dict:
    """Send a Minecraft question to the configured AI backend."""
    message = message.strip()
    if not message or len(message) > 2000:
        raise ValueError("Message must contain 1 to 2000 characters")
    payload: dict[str, str] = {"message": message, "provider": provider}
    if model:
        if len(model) > 120:
            raise ValueError("Model name is too long")
        payload["model"] = model
    try:
        async with httpx.AsyncClient(timeout=130) as client:
            response = await client.post(f"{BACKEND_URL}/chat", json=payload)
            response.raise_for_status()
            return response.json()
    except httpx.HTTPStatusError as exc:
        detail = "The AI backend rejected the request."
        try:
            detail = str(exc.response.json().get("detail", detail))
        except ValueError:
            pass
        return {"status": "error", "message": detail}
    except httpx.HTTPError:
        return {
            "status": "error",
            "message": "The AI backend is unavailable. Check its address and status.",
        }


@mcp.tool()
def check_minecraft_server(host: str, port: int = 25565) -> dict:
    """Read the status of one Minecraft Java server; this does not log in or join."""
    try:
        return _server_status(host, port)
    except Exception as exc:
        return {
            "online": False,
            "host": host,
            "port": port,
            "message": str(exc),
        }


if __name__ == "__main__":
    mcp.run(
        transport="streamable-http",
        host=os.environ.get("MCP_HOST", "127.0.0.1"),
        port=int(os.environ.get("MCP_PORT", "8001")),
        stateless_http=True,
        json_response=True,
    )
