#!/bin/bash
# User data de la EC2 F (BFF). Desde la EP3 el BFF tiene su propia EC2; llama a ms-catalogo (EC2 A) y a
# ms-solicitudes (EC2 B) por IP privada. JWT_ISSUER_URI y JWT_AUDIENCE usan los valores por defecto del
# application.properties (no son secretos).
set -eux
apt-get update -y
apt-get install -y openjdk-17-jdk-headless git
mkdir -p /opt/mesatech /etc/mesatech
chown ubuntu:ubuntu /opt/mesatech
chmod 750 /etc/mesatech
cat > /etc/mesatech/bff.env <<'ENV'
SERVER_PORT=8080
MS_CATALOGO_URL=http://172.31.29.78:8082
MS_SOLICITUDES_URL=http://172.31.25.32:8081
ENV
chown ubuntu:ubuntu /etc/mesatech/bff.env
chmod 600 /etc/mesatech/bff.env
sudo -u ubuntu -H bash -c 'cd ~ && git clone https://github.com/Sleguerduoc/mesatech.git mesatech-src && cd mesatech-src/bff && chmod +x mvnw && ./mvnw -q -B clean package -DskipTests && cp target/*-SNAPSHOT.jar /opt/mesatech/bff.jar'
cp /home/ubuntu/mesatech-src/infra/deploy/mesatech-bff.service /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now mesatech-bff
