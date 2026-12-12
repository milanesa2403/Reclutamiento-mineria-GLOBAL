# Plataforma global de reclutamiento minero

Plataforma web para conectar empresas mineras y postulantes. Las empresas publican convocatorias y revisan candidatos; los postulantes crean su perfil, suben su CV y postulan.

Todo se despliega en AWS con Terraform y GitHub Actions, sobre una arquitectura de alta disponibilidad en dos zonas de disponibilidad.

## Contenido

- [Arquitectura](#arquitectura)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Ramas y ambientes](#ramas-y-ambientes)
- [Pipeline (GitHub Actions)](#pipeline-github-actions)
- [Infraestructura (Terraform)](#infraestructura-terraform)
- [Backend](#backend)
- [Frontend](#frontend)
- [Configuración de AWS y GitHub](#configuración-de-aws-y-github)
- [Comandos](#comandos)
- [Fuentes](#fuentes)

## Arquitectura

Región principal `us-east-2` y región secundaria `sa-east-1` para las copias de respaldo.

| Capa | Servicios |
|---|---|
| Entrada | Route 53, CloudFront (CDN + HTTPS), AWS Certificate Manager, AWS WAF (límite por IP) |
| Frontend | S3 privado con acceso solo desde CloudFront (OAC) |
| API | Internet Gateway, Application Load Balancer (subredes públicas A y B), EC2 con Auto Scaling (contenedor del backend desde ECR) |
| Autenticación | Amazon Cognito (tokens JWT y grupos por rol) |
| Datos | RDS PostgreSQL 16 cifrada, S3 de CVs con versionado y replicación a `sa-east-1` |
| Procesamiento de CVs | SQS con cola de mensajes fallidos (DLQ) y Lambda `procesar_cv` que valida el archivo y registra el resultado en la base |
| Secretos y cifrado | Secrets Manager (contraseña de RDS) y llaves KMS con rotación |
| Observabilidad | CloudWatch (logs, métricas, alarmas, dashboard), SNS (alertas por correo) y CloudTrail (auditoría) |
| Despliegue | GitHub Actions, Terraform, Ansible por Session Manager (SSM, sin SSH) |

El tráfico de usuarios entra por CloudFront: las páginas se sirven desde S3 y las rutas `/api/*` van al ALB. El diagrama de la arquitectura está en `Diagrama Infra.drawio`.

## Estructura del repositorio

```
backend/    API REST en Spring Boot (Java 17), Flyway, Docker y docker-compose local
frontend/   React + Vite + TypeScript
iac/
  terraform/   Infraestructura como código (AWS)
  ansible/     Playbook de despliegue del backend en las EC2 (por SSM)
  lambdas/     Lambda procesar_cv (Python)
  opa/         Políticas de OPA/Conftest que validan el plan de Terraform
  iam/         Plantillas de la política y la confianza del rol de GitHub Actions
.github/
  workflows/   Pipeline, destruir infraestructura y restaurar base de datos
```

## Ramas y ambientes

| Rama | Ambiente | Notas |
|---|---|---|
| `main` | prod | Versión final. El despliegue exige aprobación manual (environment `aprobacion-prod`) |
| `development` | dev | Aquí se une todo el trabajo del equipo |
| `releases/...` | qa | Avances de cada integrante; se hace pull request a `development` |
| `feature/**`, `fix/**` | — | Solo corren las pruebas y validaciones, sin desplegar |

Tamaño de cada ambiente:

| | dev | qa | prod |
|---|---|---|---|
| EC2 | t3.small | t3.small | c6i.large |
| Auto Scaling (mín – máx) | 1 – 2 | 1 – 3 | 2 – 12 |
| RDS | db.t4g.micro | db.t4g.micro | db.m6g.large |
| RDS Multi-AZ | No | No | Sí |

El Auto Scaling agrega una instancia cuando la CPU pasa de 70 %.

## Pipeline (GitHub Actions)

Archivo: `.github/workflows/github-actions-ReclutamientoMineria.yml`. Se ejecuta en cada push y en cada pull request hacia `development` o `main`. La conexión con AWS es por OIDC, sin llaves guardadas.

| Job | Qué hace |
|---|---|
| Probar-Backend | `mvn verify` con JaCoCo; falla si la cobertura de líneas es menor a 70 % |
| Construir-Frontend | `npm ci` y `npm run build`; sube el resultado como artefacto |
| Validar-Infraestructura | `terraform fmt`, `init`, `validate`, sintaxis del playbook de Ansible y pruebas de las políticas de OPA |
| Aprobar-Produccion | Solo en `main`; espera la aprobación manual |
| Publicar-Infraestructura | Crea el bucket del estado si no existe, `terraform plan`, valida el plan con OPA/Conftest, `apply` y crea los usuarios de demo en Cognito |
| Publicar-Backend | Construye la imagen Docker, la sube a ECR y registra la versión en SSM Parameter Store |
| Desplegar-con-Ansible | Despliega la imagen en las EC2 por SSM, una instancia a la vez |
| Publicar-Frontend | Sincroniza el build con S3 e invalida la caché de CloudFront |
| Comprobar-Publicacion | Hace `curl` a la página y a `/api/health` hasta que respondan |

Otros workflows:

- `destruir.yml`: destroy manual. Se elige el ambiente (`dev`, `qa` o `prod`), se ejecuta desde la rama que le corresponde y hay que escribir `destroy` para confirmar. También borra las copias de respaldo de la región secundaria.
- `restaurar-bd.yml`: manual. `restaurar` crea la RDS restaurada en la zona B desde el último respaldo y `volver` regresa a la base principal. Antes hay que cambiar la variable `RESTAURAR_BD` del repositorio al mismo valor (`true` o `false`) para que el pipeline normal no deshaga el cambio.

## Infraestructura (Terraform)

Carpeta `iac/terraform`. Terraform 1.10.5. El estado se guarda en S3 con una llave por ambiente: `reclutamiento-minero/<ambiente>/terraform.tfstate`.

| Archivo | Qué crea |
|---|---|
| `main.tf`, `variables.tf`, `outputs.tf` | Versión de Terraform, providers, backend S3, variables, tamaños por ambiente y salidas |
| `network.tf` | VPC `10.0.0.0/16`, subredes públicas y privadas en las zonas A y B, tablas de rutas, endpoint de S3 y flow logs |
| `security.tf` | Security groups: el ALB recibe HTTPS, las EC2 solo aceptan tráfico del ALB y la RDS solo de las EC2 y de la Lambda |
| `waf.tf` | AWS WAF con límite de peticiones por IP, asociado al ALB, con logs |
| `loadbalancer.tf` | ALB, target group con health check en `/api/health` y logs de acceso en S3 |
| `compute.tf`, `templates/user_data.sh.tftpl` | Launch template (Amazon Linux 2023, IMDSv2, disco cifrado), Auto Scaling, rol con SSM y logs en CloudWatch |
| `ecr.tf` | Repositorio ECR de la imagen del backend, política de ciclo de vida y parámetro SSM con la versión desplegada |
| `ansible.tf` | Bucket que usa Ansible con el plugin de SSM |
| `database.tf` | RDS PostgreSQL 16 cifrada con SSL obligatorio, respaldos automáticos de 7 días, copia de respaldos a `sa-east-1` y RDS restaurada en la zona B (solo tras una falla) |
| `storage.tf` | Bucket de CVs con versionado y cifrado replicado a `sa-east-1`, y bucket de logs |
| `frontend.tf` | Bucket privado del frontend y distribución de CloudFront con OAC, función para la SPA y cabeceras de seguridad |
| `dominio.tf` | Certificados ACM y registros de Route 53 (si se define la variable `dominio`) |
| `cognito.tf` | User pool, cliente del frontend y grupos por rol |
| `colas.tf` | Cola SQS de CVs con DLQ, Lambda `procesar_cv`, endpoint de Secrets Manager y alarma de la DLQ |
| `monitoring.tf` | Tema SNS con correos, alarmas (errores 5xx, latencia p95, instancias no sanas, CPU, conexiones y espacio de RDS) y dashboard |
| `audit.tf` | CloudTrail con validación de archivos, bucket propio y envío a CloudWatch |
| `kms.tf` | Llaves KMS con rotación en la región principal y en la secundaria |

Variables principales: `environment`, `aws_region`, `replica_region`, `dominio`, `alert_emails`, `waf_rate_limit`, `log_retention_days`, `restaurar_bd` y las protecciones contra borrado (`alb_deletion_protection`, `db_deletion_protection`, `deletion_protection`).

### Políticas de OPA

En `iac/opa` hay reglas que se prueban en cada push y se aplican al plan antes del `apply`. Si el plan las incumple, el despliegue se detiene. Revisan, por ejemplo:

- Todos los buckets de S3 con bloqueo de acceso público.
- Bases de datos y colas cifradas, bases no públicas y respaldos de al menos 7 días.
- Instancias con IMDSv2 y solo tipos de instancia y clases de RDS permitidos.
- Solo el puerto 443 abierto a internet.

### Ansible

`iac/ansible/desplegar.yml` entra a las EC2 por Session Manager (sin SSH ni puertos abiertos), ejecuta el script de despliegue con la imagen publicada y espera a que `/api/health` responda. El inventario se arma desde AWS (`inventario/aws_ec2.yml`) según el ambiente.

## Backend

Carpeta `backend`. API REST con Spring Boot 3.5 y Java 17. Base de datos PostgreSQL con migraciones de Flyway (`V1__esquema.sql`, `V2__datos_demo.sql`). La autenticación valida los tokens JWT de Cognito y los permisos dependen del rol del usuario (empresa o postulante).

| Ruta | Uso |
|---|---|
| `/api/health` | Salud del servicio (health check del ALB) |
| `/api/auth` | Registro de empresas y postulantes |
| `/api/public/**` | Convocatorias, sectores mineros, ubigeo y configuración pública |
| `/api/postulantes/me` | Perfil y CV del postulante |
| `/api/postulaciones` | Postulaciones del postulante |
| `/api/empresa` | Perfil de la empresa y sus candidatos |
| `/api/empresa/convocatorias` | Publicar, cerrar y consultar convocatorias, y cambiar el estado de las postulaciones |

Los CVs (máximo 5 MB) se guardan en S3 y se descargan con URL firmadas de 5 minutos. Al subir un CV se envía un mensaje a SQS y la Lambda `procesar_cv` calcula su hash, valida el tipo y tamaño, y registra el resultado en la tabla `cv_procesado`.

### Ejecutar en local

Requisitos: Java 17, Maven y Docker.

```
cd backend
docker compose up -d postgres-local   # PostgreSQL en el puerto 5433
mvn verify                            # compila y corre las pruebas
mvn spring-boot:run                   # http://localhost:8080
```

La configuración se lee de variables de entorno o de un archivo `backend/.env`: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, `APP_S3_BUCKET`, `APP_SQS_CV_URL`, `COGNITO_ISSUER_URI` y `COGNITO_CLIENT_ID`. Sin bucket ni cola configurados, la subida de CVs no está disponible.

Para levantar también el backend en contenedor: `docker compose --profile completo up --build`.

## Frontend

Carpeta `frontend`. React + Vite + TypeScript, con inicio de sesión mediante Cognito.

- Inicio con la presentación de la plataforma, registro y recuperación de contraseña.
- Postulantes: perfil, CV, búsqueda de convocatorias, detalle y sus postulaciones.
- Empresas: publicar convocatorias, ver las propias y revisar a los postulantes.

```
cd frontend
npm ci
npm run dev       # http://localhost:5173
npm run build     # genera frontend/dist
```

En producción la API se llama por la misma URL de CloudFront (`/api/*`), por eso el build usa `VITE_API_URL` vacío.

## Configuración de AWS y GitHub

**En AWS**
- Región `us-east-2`, MFA y alerta de presupuesto.
- Proveedor OIDC de GitHub y un rol para GitHub Actions. Las plantillas están en `iac/iam/` (`trust-policy.json` y `terraform-policy.json`). Hay que reemplazar `<TF_STATE_BUCKET>` y `<AWS_ACCOUNT_ID>` y actualizar la política del rol antes del primer apply, y cada vez que se agregue un servicio nuevo.
- El bucket del estado de Terraform lo crea el pipeline si no existe.
- Para usar un dominio propio, la zona de Route 53 debe existir antes de desplegar.

**En GitHub**
- Environments: `dev`, `qa`, `prod` y `aprobacion-prod` (con revisores obligatorios).
- Variables: `AWS_REGION`, `AWS_ROLE_ARN`, `TF_STATE_BUCKET`, `DOMINIO`, `ALERT_EMAILS` y `RESTAURAR_BD`.
- Secreto: `CLAVE_USUARIOS_DEMO` (contraseña de los usuarios de demo `empresa@minerainfra.com` y `postulante@minerainfra.com`; si no existe, no se crean).

## Comandos

Se ejecutan en la terminal de VS Code con Git Bash.

1. Clonar el repositorio
```
git clone https://github.com/milanesa2403/Reclutamiento-mineria-GLOBAL.git
cd Reclutamiento-mineria-GLOBAL
```

2. Crear una rama para subir un avance
```
git checkout development
git pull
git checkout -b releases/nombre-del-avance
git add .
git commit -m "mensaje"
git push -u origin releases/nombre-del-avance
```
Luego se hace el pull request a `development` en GitHub.

3. Probar la infraestructura sin conectarse a AWS
```
terraform -chdir=iac/terraform fmt -recursive
terraform -chdir=iac/terraform init -backend=false
terraform -chdir=iac/terraform validate
docker run --rm -v "$PWD":/project -w /project openpolicyagent/conftest:v0.56.0 verify --policy iac/opa
```

4. Desplegar
Hacer push o merge en la rama del ambiente (`development`, `releases/...` o `main`). El pipeline prueba, valida, aplica Terraform, publica backend y frontend, despliega con Ansible y comprueba con `curl`.

5. Eliminar todo
Actions > Destruir Infraestructura > Run workflow. Elegir el ambiente desde la rama que le corresponde y escribir `destroy`.

6. Restaurar la base de datos en la zona B
Cambiar la variable `RESTAURAR_BD` a `true` y ejecutar Actions > Restaurar Base de Datos en Zona B con la acción `restaurar`. Para regresar, usar `volver` y dejar `RESTAURAR_BD` en `false`.

## Fuentes

- https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/trigger-a-workflow
- https://docs.github.com/en/actions/how-tos/secure-your-work/security-harden-deployments/oidc-in-aws
- https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments
- https://github.com/aws-actions/configure-aws-credentials
- https://github.com/hashicorp/setup-terraform
- https://registry.terraform.io/providers/hashicorp/aws/latest/docs
- https://developer.hashicorp.com/terraform/language/backend/s3
- https://developer.hashicorp.com/terraform/cli/commands
- https://www.openpolicyagent.org/docs/latest/
- https://www.conftest.dev/
- https://docs.ansible.com/ansible/latest/collections/community/aws/aws_ssm_connection.html
- https://docs.aws.amazon.com/IAM/latest/UserGuide/id_roles_create_for-idp_oidc.html
- https://docs.spring.io/spring-boot/index.html
