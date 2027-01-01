#!/usr/bin/env python3
"""Tap / key the Tinydroid --serve WebSocket (stdlib only).

Tinydroid's web UI talks to ws://HOST/ws with text messages:
  t 0 X Y  pointer down, t 2 X Y move, t 1 X Y up (device pixels)
  k 0 CODE SHIFT  key down, k 1 CODE SHIFT key up (Android keycodes;
  4 = Back, 3 = Home, 66 = Enter, 67 = Delete)
  x TEXT  type text (when a text field is focused)

Usage:
  ws_tap.py tap X Y [X2 Y2 ...]   tap one or more points
  ws_tap.py swipe X1 Y1 X2 Y2 [MS]
  ws_tap.py key CODE              press an Android keycode
  ws_tap.py text "hello"          type text
  ws_tap.py send "raw message"
"""
import base64
import os
import socket
import struct
import sys
import time


def ws_connect(host="localhost", port=8901):
    s = socket.create_connection((host, port), timeout=10)
    key = base64.b64encode(os.urandom(16)).decode()
    req = (
        f"GET /ws HTTP/1.1\r\nHost: {host}:{port}\r\n"
        "Upgrade: websocket\r\nConnection: Upgrade\r\n"
        f"Origin: http://{host}:{port}\r\n"
        f"Sec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n"
    )
    s.sendall(req.encode())
    buf = b""
    while b"\r\n\r\n" not in buf:
        buf += s.recv(4096)
    assert b"101" in buf.split(b"\r\n")[0], buf[:200]
    return s


def ws_send(s, text):
    data = text.encode()
    header = bytearray([0x81])
    n = len(data)
    if n < 126:
        header.append(0x80 | n)
    elif n < 65536:
        header.append(0x80 | 126)
        header += struct.pack(">H", n)
    else:
        header.append(0x80 | 127)
        header += struct.pack(">Q", n)
    mask = os.urandom(4)
    header += mask
    masked = bytes(b ^ mask[i % 4] for i, b in enumerate(data))
    s.sendall(bytes(header) + masked)


def tap(s, x, y):
    ws_send(s, f"t 0 {x} {y}")
    time.sleep(0.08)
    ws_send(s, f"t 1 {x} {y}")
    time.sleep(0.3)


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return 1
    host = os.environ.get("TINY_HOST", "localhost")
    port = int(os.environ.get("TINY_PORT", "8901"))
    s = ws_connect(host, port)
    try:
        cmd = args[0]
        if cmd == "tap":
            pts = [int(v) for v in args[1:]]
            for i in range(0, len(pts), 2):
                tap(s, pts[i], pts[i + 1])
        elif cmd == "swipe":
            x1, y1, x2, y2 = (int(v) for v in args[1:5])
            ms = int(args[5]) if len(args) > 5 else 300
            ws_send(s, f"t 0 {x1} {y1}")
            steps = max(2, ms // 30)
            for i in range(1, steps + 1):
                x = x1 + (x2 - x1) * i // steps
                y = y1 + (y2 - y1) * i // steps
                ws_send(s, f"t 2 {x} {y}")
                time.sleep(0.03)
            ws_send(s, f"t 1 {x2} {y2}")
            time.sleep(0.3)
        elif cmd == "key":
            code = args[1]
            ws_send(s, f"k 0 {code} 0")
            time.sleep(0.08)
            ws_send(s, f"k 1 {code} 0")
            time.sleep(0.3)
        elif cmd == "text":
            ws_send(s, "x " + " ".join(args[1:]))
            time.sleep(0.3)
        elif cmd == "send":
            ws_send(s, " ".join(args[1:]))
            time.sleep(0.3)
        else:
            print("unknown command:", cmd)
            return 1
    finally:
        s.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
