#!/bin/sh
# Start Cloudflare WARP userspace SOCKS5 proxy in background (IPv4)
warp-plus -4 --bind 127.0.0.1:8086 -v >/tmp/warp.log 2>&1 &
exec uvicorn main:app --host 0.0.0.0 --port 8000
