#!/bin/bash
# User data de la EC2 E (React). Sirve el build de React con Nginx por HTTPS (certificado autofirmado).
# El build es el mismo que se publicó en la EP2 (bucket mesatech-web-845923697924); se copia con el rol de la instancia.
set -eux
apt-get update -y
apt-get install -y nginx openssl
snap install aws-cli --classic
mkdir -p /var/www/mesatech /etc/nginx/ssl
/snap/bin/aws s3 sync s3://mesatech-web-845923697924 /var/www/mesatech --region us-east-1
openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout /etc/nginx/ssl/mesatech.key -out /etc/nginx/ssl/mesatech.crt -subj "/CN=mesatech-web"
cat > /etc/nginx/sites-available/mesatech <<'NGINX'
server {
    listen 80 default_server;
    return 301 https://$host$request_uri;
}
server {
    listen 443 ssl default_server;
    ssl_certificate     /etc/nginx/ssl/mesatech.crt;
    ssl_certificate_key /etc/nginx/ssl/mesatech.key;
    root /var/www/mesatech;
    index index.html;
    location / {
        try_files $uri $uri/ /index.html;
    }
}
NGINX
rm -f /etc/nginx/sites-enabled/default
ln -sf /etc/nginx/sites-available/mesatech /etc/nginx/sites-enabled/mesatech
nginx -t
systemctl restart nginx
