#!/bin/sh
# Start Cloudflare WARP userspace SOCKS5 proxy in background (no root/NET_ADMIN required)
warp-plus --bind 127.0.0.1:8086 >/tmp/warp.log 2>&1 &
sleep 2
exec uvicorn main:app --host 0.0.0.0 --port 8000
