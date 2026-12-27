#!/usr/bin/env python3
"""Check that installed apps can still update yt-dlp.

1. The live certificates of GitHub match the pins in network_security_config.xml.
2. The newest stable release publishes the engine and its SHA-256, and both agree.

Requires Python 3.13 (SSLSocket.get_verified_chain) and the openssl command.
"""

from __future__ import annotations

import base64
import hashlib
import socket
import ssl
import subprocess
import sys
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import urlsplit

CONFIG = Path(__file__).resolve().parent.parent / "app/src/main/res/xml/network_security_config.xml"
LATEST = "https://github.com/yt-dlp/yt-dlp/releases/latest/download"
TIMEOUT = 30


def pins_for(host: str, config: Path = CONFIG) -> set[str]:
    """Pins of the most specific domain-config that covers the host, like Android does."""
    best: tuple[int, set[str]] = (-1, set())
    for block in ET.parse(config).getroot().iter("domain-config"):
        for domain in block.findall("domain"):
            name = (domain.text or "").strip()
            covered = host == name or (domain.get("includeSubdomains") == "true" and host.endswith("." + name))
            if covered and len(name) > best[0]:
                best = (len(name), {(pin.text or "").strip() for pin in block.iter("pin")})
    return best[1]


def spki_pin(certificate: bytes) -> str:
    pem = ssl.DER_cert_to_PEM_cert(certificate).encode()
    public_key = subprocess.run(
        ["openssl", "x509", "-noout", "-pubkey"], input=pem, capture_output=True, check=True
    ).stdout
    der = subprocess.run(
        ["openssl", "pkey", "-pubin", "-outform", "der"], input=public_key, capture_output=True, check=True
    ).stdout
    return base64.b64encode(hashlib.sha256(der).digest()).decode()


def live_chain(host: str) -> list[bytes]:
    context = ssl.create_default_context()
    with socket.create_connection((host, 443), timeout=TIMEOUT) as raw:
        with context.wrap_socket(raw, server_hostname=host) as connection:
            return connection.get_verified_chain()


def fetch(name: str) -> tuple[bytes, str]:
    with urllib.request.urlopen(f"{LATEST}/{name}", timeout=TIMEOUT) as response:
        return response.read(), response.geturl()


def main() -> int:
    errors = []
    listing, _ = fetch("SHA2-256SUMS")
    engine, final_url = fetch("yt-dlp")

    hosts = ["github.com", urlsplit(final_url).hostname or ""]
    for host in hosts:
        pins = pins_for(host)
        found = [spki_pin(certificate) for certificate in live_chain(host)]
        matches = not pins or bool(pins.intersection(found))
        print(f"{'OK ' if matches else 'MAL'} {host}: {' '.join(found)}")
        if not matches:
            errors.append(f"los pines de {host} ya no coinciden: la app no podrá actualizar el motor")

    published = {
        parts[1].lstrip("*"): parts[0].lower()
        for parts in (line.split(maxsplit=1) for line in listing.decode().splitlines())
        if len(parts) == 2
    }
    if published.get("yt-dlp") != hashlib.sha256(engine).hexdigest():
        errors.append("el hash de yt-dlp no coincide con SHA2-256SUMS")

    for error in errors:
        print(f"::error::{error}", file=sys.stderr)
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
