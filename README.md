# Kubernetes Monitoring with Prometheus & Grafana (Spring Boot)

Complete guide to set up monitoring stack for Spring Boot applications running on Kubernetes using Prometheus and Grafana.

## Prerequisites

- Docker installed and running
- Internet connection for downloading dependencies

## Installation Steps

### 1. Install Required Tools

Install Minikube with Docker driver:
```bash
# For Linux
curl -LO https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64
sudo install minikube-linux-amd64 /usr/local/bin/minikube

# For macOS
brew install minikube

# For Windows
choco install minikube
```

Install kubectl:
```bash
# For Linux
curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
sudo install -o root -g root -m 0755 kubectl /usr/local/bin/kubectl

# For macOS
brew install kubectl

# For Windows
choco install kubernetes-cli
```

Install Helm:
```bash
# For Linux
curl https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3 | bash

# For macOS
brew install helm

# For Windows
choco install kubernetes-helm
```

### 2. Start Minikube Cluster

```bash
minikube start --driver=docker
```

Verify the cluster is running:
```bash
kubectl cluster-info
kubectl get nodes
```

### 3. Create Monitoring Namespace

```bash
kubectl create namespace monitoring
```

### 4. Create Grafana SMTP Secret

Create secret for Grafana email notifications:
```bash
kubectl create secret generic grafana-smtp \
  -n monitoring \
  --from-literal=smtp_user=test@gmail.com \
  --from-literal=smtp_password="YOUR_SMTP_PASSWORD"
```

**Note:** Replace `YOUR_SMTP_PASSWORD` with your actual SMTP password or app-specific password.

### 5. Install Prometheus & Grafana Stack

Add Prometheus community Helm repository:
```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update
```

Install the monitoring stack using custom configuration:
```bash
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack \
  -n monitoring \
  -f grafana/grafana-values.yaml
```

Verify the installation:
```bash
kubectl get pods -n monitoring
kubectl get svc -n monitoring
```

### 6. Deploy Spring Boot Application

Apply Kubernetes manifests to deploy your application:
```bash
kubectl apply -f k8s/
```

Verify deployment:
```bash
kubectl get deployments
kubectl get pods
kubectl get services
```

### 7. Access Prometheus & Grafana

Export Prometheus service:
```bash
kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090:9090
```

Access Prometheus at: `http://localhost:9090`

Export Grafana service:
```bash
kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80
```

Access Grafana at: `http://localhost:3000`

**Default Grafana Credentials:**
- Username: `admin`
- Password: `prom-operator` (or check your `grafana-values.yaml`)

### 8. Import Dashboard

1. Log in to Grafana
2. Navigate to **Dashboards** → **Import**
3. Upload the dashboard JSON file: `grafana/dashboard.json`
4. Select the Prometheus data source
5. Click **Import**

### 9. Configure Email Alerts

1. In Grafana, go to **Alerting** → **Contact points**
2. Add a new contact point with email configuration
3. Create alert rules:
   - Navigate to **Alerting** → **Alert rules**
   - Click **New alert rule**
   - Define conditions and thresholds
   - Attach the email contact point
4. Save and test the alert

**Email Configuration (already set via SMTP secret):**
- SMTP server details should be configured in `grafana-values.yaml`
- Credentials are pulled from the `grafana-smtp` secret

## Configuration Files

### Directory Structure
```
.
├── grafana/
│   ├── grafana-values.yaml    # Helm values for Grafana configuration
│   └── dashboard.json          # Pre-configured dashboard
└── k8s/
    └── spring-deployment.yaml         # Application deployment, service et ServiceMonitor 
```

## Useful Commands

Check monitoring stack status:
```bash
kubectl get all -n monitoring
```

View logs:
```bash
kubectl logs -n monitoring -l app.kubernetes.io/name=grafana
kubectl logs -n monitoring -l app.kubernetes.io/name=prometheus
```

Restart pods:
```bash
kubectl rollout restart deployment -n monitoring
```

Uninstall monitoring stack:
```bash
helm uninstall monitoring -n monitoring
kubectl delete namespace monitoring
```

## Troubleshooting

**Pods not starting:**
```bash
kubectl describe pod <pod-name> -n monitoring
```

**Service not accessible:**
```bash
kubectl get svc -n monitoring
minikube service list
```

**Check Prometheus targets:**
- Access Prometheus UI → Status → Targets
- Verify your Spring Boot application appears in the targets list


## Testing Monitoring & Alerts

### Access Spring Boot Application

Port-forward the application service:
```bash
kubectl port-forward svc/spring-app-service -n monitoring 8080:8080
```

### Test 1: JVM Heap Memory Trend

Monitor JVM heap memory usage over time:

1. Open Grafana dashboard (imported from `dashboard.json`)
2. Locate the **JVM Heap Memory** panel
![RAM](images/RAM.png)

3. Send memory load requests:
```bash
# Load 70MB into memory
curl "http://127.0.0.1:8080/load/memory?mb=70"

# Load additional memory to trigger alert
curl "http://127.0.0.1:8080/load/memory?mb=100"
curl "http://127.0.0.1:8080/load/memory?mb=150"
```

4. Observe the heap memory trend graph in Grafana
5. Watch for memory usage increase in real-time
![RAM](images/RAM_max.png)

**Expected Results:**
- Graph shows increasing heap memory usage
- Memory metrics update every 15-30 seconds
- Trend line shows gradual increase after each request


### Test 2: CPU Process Usage Trend

Monitor CPU usage patterns:

1. Locate the **CPU Usage** panel in Grafana dashboard
![CPU](images/CPU.png)

2. Send CPU-intensive requests:
```bash
# Generate CPU load
curl "http://127.0.0.1:8080/load/cpu?duration=30"
```

3. Observe CPU usage spike and trend in the dashboard
4. Monitor the CPU percentage over time

**Expected Results:**
- CPU usage increases during load generation
- Graph shows spike followed by normalization
- Baseline CPU usage visible after load completes

### Test 3: Email Alert Notification

Trigger high memory alert to receive email notification:

1. Ensure alert rules are configured in Grafana:
   - Alert condition: JVM Heap Memory > 80% threshold
   - Contact point: Email configured with SMTP secret

2. Generate sustained memory load:
```bash
# Trigger alert by loading significant memory
curl "http://127.0.0.1:8080/load/memory?mb=200"
curl "http://127.0.0.1:8080/load/memory?mb=250"
```

3. Wait 1-3 minutes for alert evaluation

4. Check email inbox for **firing alert notification**
![Alert](images/Alert.png)

**Expected Email Content:**
- Alert name: "High JVM Heap Memory Usage"
- Status: **FIRING**
- Current value: Memory usage percentage
- Timestamp and severity level
- Link to Grafana dashboard

5. Verify alert status in Grafana:
```bash
# Check Grafana UI: Alerting → Alert rules
# Status should show "Firing" in red
```

6. Clear memory to resolve alert:
```bash
# Call garbage collection endpoint (if implemented)
curl "http://127.0.0.1:8080/load/memory/clear"
```

7. Receive **resolved alert notification** email after memory drops below threshold

### Troubleshooting Tests

**No metrics appearing:**
- Verify ServiceMonitor is created: `kubectl get servicemonitor -n monitoring`
- Check Prometheus targets include your app
- Ensure Spring Boot Actuator metrics endpoint is exposed: `/actuator/prometheus`

**Alerts not firing:**
- Verify alert rules: `kubectl get prometheusrules -n monitoring`
- Check alert evaluation time (default: 1-2 minutes)
- Ensure SMTP credentials are correct in secret

**Email not received:**
- Check Grafana logs: `kubectl logs -n monitoring -l app.kubernetes.io/name=grafana | grep smtp`
- Test SMTP connection from Grafana UI: Alerting → Contact points → Test
- Verify SMTP port (usually 587 or 465) is accessible


## Additional Resources

- [Prometheus Documentation](https://prometheus.io/docs/)
- [Grafana Documentation](https://grafana.com/docs/)
- [kube-prometheus-stack Chart](https://github.com/prometheus-community/helm-charts/tree/main/charts/kube-prometheus-stack)
- [Spring Boot Actuator Metrics](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html#actuator.metrics)


## License

MIT License
