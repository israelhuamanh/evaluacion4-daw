FROM grafana/grafana:11.5.2
USER root
COPY provisioning/datasources/datasource.yml /etc/grafana/provisioning/datasources/datasource.yml
COPY provisioning/dashboards/dashboard.yml /etc/grafana/provisioning/dashboards/dashboard.yml
COPY dashboards/mantenimiento-microservicios.json /var/lib/grafana/dashboards/mantenimiento-microservicios.json
COPY entrypoint.sh /entrypoint-custom.sh
RUN sed -i 's/\r$//' /entrypoint-custom.sh && chmod +x /entrypoint-custom.sh && chown -R 472:0 /var/lib/grafana /etc/grafana/provisioning
USER 472
EXPOSE 3000
ENTRYPOINT ["/entrypoint-custom.sh"]