FROM python:3.12-slim

RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg nodejs curl unzip ca-certificates \
    && curl -fsSL https://github.com/bepass-org/warp-plus/releases/download/v1.2.6/warp-plus_linux-amd64.zip -o /tmp/warp.zip \
    && unzip -q /tmp/warp.zip -d /tmp/warp \
    && mv /tmp/warp/warp-plus /usr/local/bin/warp-plus \
    && chmod +x /usr/local/bin/warp-plus \
    && rm -rf /tmp/warp.zip /tmp/warp /var/lib/apt/lists/*

WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY main.py start.sh ./
RUN sed -i 's/\r$//' /app/start.sh && chmod +x /app/start.sh

EXPOSE 8000
CMD ["/app/start.sh"]
