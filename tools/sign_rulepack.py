#!/usr/bin/env python3
"""Offline RFC 8032 Ed25519 keygen/sign/verify utility for Offline VN Anti-Scam rulepacks.

Keep private keys strictly OUTSIDE this repository (never commit *.key or secret files).
Requires: pip install cryptography
"""
import argparse
import base64
from pathlib import Path


def _load_crypto():
    try:
        from cryptography.hazmat.primitives.asymmetric.ed25519 import (
            Ed25519PrivateKey,
            Ed25519PublicKey,
        )
        from cryptography.hazmat.primitives import serialization
        return Ed25519PrivateKey, Ed25519PublicKey, serialization
    except ImportError as exc:
        raise SystemExit("Install dependency first: pip install cryptography") from exc


def cmd_keygen(args: argparse.Namespace) -> None:
    Ed25519PrivateKey, _, serialization = _load_crypto()
    priv = Ed25519PrivateKey.generate()
    pub = priv.public_key()
    raw_priv = priv.private_bytes(
        serialization.Encoding.Raw,
        serialization.PrivateFormat.Raw,
        serialization.NoEncryption(),
    )
    raw_pub = pub.public_bytes(
        serialization.Encoding.Raw,
        serialization.PublicFormat.Raw,
    )
    Path(args.private_out).write_text(base64.b64encode(raw_priv).decode("ascii"), encoding="utf-8")
    Path(args.public_out).write_text(base64.b64encode(raw_pub).decode("ascii"), encoding="utf-8")
    print(f"Wrote raw 32-byte Ed25519 private key to {args.private_out} (KEEP OFFLINE!)")
    print(f"Wrote raw 32-byte Ed25519 public key  to {args.public_out}")


def cmd_sign(args: argparse.Namespace) -> None:
    Ed25519PrivateKey, _, _ = _load_crypto()
    raw_priv = base64.b64decode(Path(args.private_key).read_text(encoding="utf-8").strip())
    priv = Ed25519PrivateKey.from_private_bytes(raw_priv)
    payload_bytes = Path(args.payload).read_bytes()
    sig_b64 = base64.b64encode(priv.sign(payload_bytes)).decode("ascii")
    Path(args.sig_out).write_text(sig_b64, encoding="utf-8")
    print(f"Signed {args.payload} -> {args.sig_out} ({len(base64.b64decode(sig_b64))} bytes)")


def cmd_verify(args: argparse.Namespace) -> None:
    _, Ed25519PublicKey, _ = _load_crypto()
    raw_pub = base64.b64decode(Path(args.public_key).read_text(encoding="utf-8").strip())
    pub = Ed25519PublicKey.from_public_bytes(raw_pub)
    payload_bytes = Path(args.payload).read_bytes()
    sig_bytes = base64.b64decode(Path(args.sig).read_text(encoding="utf-8").strip())
    pub.verify(sig_bytes, payload_bytes)
    print("SIGNATURE VALID")


def main() -> None:
    parser = argparse.ArgumentParser(description="Ed25519 rulepack signing tool")
    sub = parser.add_subparsers(dest="command", required=True)

    p_gen = sub.add_parser("keygen", help="Generate raw Ed25519 Base64 keypair")
    p_gen.add_argument("--private-out", required=True)
    p_gen.add_argument("--public-out", required=True)
    p_gen.set_defaults(func=cmd_keygen)

    p_sign = sub.add_parser("sign", help="Sign rulepack JSON bytes with private key")
    p_sign.add_argument("--private-key", required=True)
    p_sign.add_argument("--payload", required=True)
    p_sign.add_argument("--sig-out", required=True)
    p_sign.set_defaults(func=cmd_sign)

    p_ver = sub.add_parser("verify", help="Verify detached signature against public key")
    p_ver.add_argument("--public-key", required=True)
    p_ver.add_argument("--payload", required=True)
    p_ver.add_argument("--sig", required=True)
    p_ver.set_defaults(func=cmd_verify)

    args = parser.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
