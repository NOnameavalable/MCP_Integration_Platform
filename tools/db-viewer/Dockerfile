# Read-only live viewer for the gateway database (local debugging only).
FROM python:3.13-slim
WORKDIR /app
COPY app.py index.html ./
# Same uid/gid as the gateway so SQLite can share the WAL index files in /data.
USER 10001:999
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8080/healthz')"
CMD ["python", "-u", "app.py"]
