// Throwaway, loopback-only HTML preview. No dependencies and no device access.
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
http.createServer((req, res) => {
  if (new URL(req.url, 'http://localhost').pathname !== '/') {
    res.writeHead(404).end();
    return;
  }
  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
  res.end(fs.readFileSync(path.join(__dirname, 'index.html')));
}).listen(4178, '127.0.0.1', () => console.log('Sonora UI prototype: http://127.0.0.1:4178/?variant=A'));
