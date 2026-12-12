# MINTRA: plataforma de reclutamiento minero

Aplicación web para que empresas mineras y contratistas publiquen convocatorias y gestionen postulantes, y para que los trabajadores postulen con su CV. El repositorio incluye el backend, el frontend y la infraestructura en AWS definida con Terraform, con despliegue automático desde GitHub Actions.

Proyecto del curso Infraestructura como Código, grupo G3.

## Funcionalidades

**Postulante**
- Registro con documento de identidad validado según el país.
- Perfil con datos de contacto y subida de CV en PDF (máximo 5 MB).
- Búsqueda de convocatorias por puesto, campamento, empresa y tipo.
- Postulación a convocatorias abiertas. Requiere tener un CV subido.
- Seguimiento del estado de cada postulación.

**Empresa**
- Registro con identificador fiscal y datos del representante.
- Publicación de convocatorias de dos tipos: planilla completa y parada de planta.
- Lista de postulantes por convocatoria, con cambio de etapa (postulado, en revisión, entrevista, aceptado, descartado), descarga del CV y exportación a CSV.
- Cierre de convocatorias.

**General**
- Inicio de sesión, verificación de correo y recuperación de contraseña con Amazon Cognito.
- Los CVs se guardan en S3, se entregan con enlaces temporales y una Lambda los revisa de forma asíncrona (tamaño, formato PDF y huella SHA-256).
- Documentación de la API con Swagger UI.

## Estructura

```
backend/    API REST en Spring Boot (Java). Migraciones Flyway en src/main/resources/db/migration
frontend/   Aplicación React con TypeScript y Vite
iac/
  terraform/   Infraestructura en AWS
  ansible/     Despliegue del backend en las EC2 por SSM
  lambdas/     Lambda procesar_cv (Python)
  opa/         Políticas que revisan el plan de Terraform
  iam/         Plantillas de las políticas del rol de GitHub Actions
.github/workflows/   Pipeline, restauración de la base de datos y destrucción
```

## Requisitos previos

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 17 o superior (el pipeline y el Dockerfile usan 21) | Backend |
| Maven | 3.9 | Backend (el repositorio no incluye `mvnw`) |
| Node.js | 22 (la que usa el pipeline) | Frontend |
| Docker y Docker Compose | Reciente | PostgreSQL local y contenedor del backend |
| Un user pool de Cognito | | Iniciar sesión en local |

Para desplegar además se necesitan una cuenta de AWS, Terraform 1.10 o superior y un repositorio en GitHub. Ver [Infraestructura y despliegue](#infraestructura-y-despliegue).

## Ejecución local

### 1. Base de datos

```
cd backend
docker compose up -d postgres-local
```

Levanta PostgreSQL 16 en el puerto `5433`, con base `reclutamiento`, usuario `postgres` y contraseña `postgres`. Flyway crea las tablas al iniciar el backend y carga los distritos, los sectores mineros y datos de demostración.

### 2. Variables de entorno

Crea `backend/.env` (está en `.gitignore`). El backend lo lee al iniciar.

```
DB_URL=jdbc:postgresql://localhost:5433/reclutamiento
DB_USERNAME=postgres
DB_PASSWORD=postgres
COGNITO_ISSUER_URI=https://cognito-idp.<region>.amazonaws.com/<user-pool-id>
COGNITO_CLIENT_ID=<id-del-cliente-de-la-app>
```

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | sin valor | Conexión a PostgreSQL. Obligatorias. |
| `DB_POOL_MAXIMO` | `5` | Tamaño máximo del pool de conexiones. |
| `COGNITO_ISSUER_URI` | vacío | URL del user pool. El backend valida con ella los tokens. |
| `COGNITO_CLIENT_ID` | vacío | Cliente de la app en Cognito. |
| `AWS_REGION` | `us-east-2` | Región de S3 y SQS. |
| `APP_S3_BUCKET` | vacío | Bucket de los CVs. Sin él no se pueden subir CVs. |
| `APP_SQS_CV_URL` | vacío | Cola de revisión de CVs. Sin ella el CV se guarda, pero no se envía a revisión. |
| `FRONTEND_URL` | `http://localhost:5173` | URL del frontend. |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Orígenes permitidos por CORS. |

Subir CVs usa S3 y SQS, así que necesita credenciales de AWS disponibles para el SDK. Si ya desplegaste un ambiente, `cognito_user_pool_id` y `cognito_client_id` salen de los outputs de Terraform. Sin Cognito configurado, solo responden `/api/health` y las rutas `/api/public/**`. El resto devuelve 401.

### 3. Backend

```
cd backend
mvn spring-boot:run
```

- API: http://localhost:8080
- Salud: http://localhost:8080/api/health
- Swagger UI: http://localhost:8080/swagger-ui.html

Para correr el backend en contenedor junto con la base de datos (requiere `backend/.env`):

```
docker compose --profile completo up --build
```

### 4. Frontend

```
cd frontend
npm ci
npm run dev
```

Abre http://localhost:5173. Por defecto llama a `http://localhost:8080`; para cambiarlo define `VITE_API_URL`. La configuración de Cognito la obtiene del backend en `/api/public/configuracion`.

Otros scripts: `npm run build` compila a `frontend/dist` y `npm run preview` sirve ese resultado.

### Usuarios de demostración

La migración `V2__datos_demo.sql` crea en la base de datos a `empresa@minerainfra.com` y `postulante@minerainfra.com`, con una convocatoria de ejemplo. Para entrar con ellos en local, crea esos dos correos en tu user pool de Cognito. En los despliegues, el pipeline los crea si el repositorio tiene el secreto `CLAVE_USUARIOS_DEMO`.

## Pruebas

```
cd backend
mvn verify
```

Son pruebas unitarias con Mockito y `@WebMvcTest`. No necesitan base de datos ni AWS. El pipeline mide la cobertura de líneas con JaCoCo y falla por debajo de 70 %.

Las políticas OPA tienen sus propias pruebas (`iac/opa/politicas_test.rego`):

```
docker run --rm -v "$PWD":/project -w /project openpolicyagent/conftest:v0.56.0 verify --policy iac/opa
```

## API

Todas las respuestas usan el formato `{ success, message, data }`, salvo los endpoints de `/api/auth`, que devuelven `mensaje` y `data`. Los endpoints protegidos esperan el token de identidad de Cognito en `Authorization: Bearer`.

| Ruta | Acceso | Descripción |
|---|---|---|
| `GET /api/health` | Público | Estado del backend y de la base de datos |
| `GET /api/public/configuracion` | Público | Datos de Cognito para el frontend |
| `GET /api/public/convocatorias`, `/{id}` | Público | Convocatorias abiertas |
| `GET /api/public/sectores-mineros` | Público | Sectores mineros |
| `GET /api/public/ubigeo/...` | Público | Departamentos, provincias y distritos |
| `GET /api/auth/yo` | Con sesión | Correo y rol del usuario |
| `POST /api/auth/register/postulante`, `/empresa` | Con sesión de Cognito | Completa el registro en el backend |
| `GET`, `PUT /api/postulantes/me` | Postulante | Perfil |
| `POST /api/postulantes/me/cv`, `GET .../cv/url` | Postulante | Subir CV y obtener enlace temporal |
| `POST /api/postulaciones`, `GET /api/postulaciones/mias` | Postulante | Postular y ver mis postulaciones |
| `GET /api/empresa/perfil` | Empresa | Perfil de la empresa |
| `GET`, `POST /api/empresa/convocatorias`, `POST .../{id}/cerrar` | Empresa | Gestión de convocatorias |
| `GET /api/empresa/convocatorias/{id}/postulaciones` | Empresa | Postulantes de una convocatoria |
| `PATCH /api/empresa/postulaciones/{id}/estado` | Empresa | Cambiar la etapa |
| `GET /api/empresa/postulaciones/{id}/cv/url` | Empresa | Enlace temporal al CV |

## Infraestructura y despliegue

### Arquitectura

Todo corre en `us-east-2`, en dos zonas de disponibilidad.

- **Entrada:** CloudFront sirve el frontend desde un bucket S3 privado (OAC) y envía `/api/*` al Application Load Balancer. Route 53 y ACM se usan solo si se define un dominio propio; si no, se entra por la dirección de CloudFront.
- **Protección:** AWS WAF delante del ALB con límite de pedidos por IP (2000 cada 5 minutos por defecto) y reglas administradas de AWS.
- **Cómputo:** Auto Scaling Group de EC2 en las subredes públicas. Cada instancia corre dos contenedores Docker: `web` (nginx con HTTPS) y `backend` (Spring Boot, imagen desde ECR). Escala por CPU con meta de 70 %. Las instancias se administran por SSM, sin SSH.
- **Datos:** RDS PostgreSQL 16 cifrada en subredes privadas, con contraseña en Secrets Manager y respaldos de 7 días copiados a `sa-east-1`. Bucket S3 de CVs con versionado y réplica en `sa-east-1`.
- **CVs:** el backend guarda el archivo en S3 y envía un mensaje a SQS. La Lambda `procesar_cv` lo revisa y registra el resultado en la tabla `cv_procesado`. Tras 5 fallos el mensaje pasa a una cola de mensajes fallidos con alarma.
- **Seguridad y monitoreo:** llaves KMS con rotación, CloudTrail, Flow Logs, alarmas de CloudWatch con aviso por correo (SNS) y un dashboard. No hay NAT Gateway; los endpoints de S3 y Secrets Manager mantienen ese tráfico dentro de la VPC.
- **Autenticación:** Amazon Cognito.

![Arquitectura](docs/Diagrama.png)

> **Captura pendiente:** guardar el diagrama de arquitectura en `docs/arquitectura.png`. No existe en el repositorio.

### Ambientes

El mismo código de Terraform se despliega con tamaños distintos según la variable `environment`. Cada ambiente guarda su estado en `reclutamiento-minero/<ambiente>/terraform.tfstate` del bucket de estado.

| | dev | qa | prod |
|---|---|---|---|
| Rama | `development` | `releases/**` | `main` |
| Despliegue del pipeline | No (solo validaciones) | Sí | Sí, con aprobación |
| EC2 | t3.small, 1 a 2 | t3.small, 1 a 3 | c6i.large, 2 a 12 |
| RDS | db.t4g.micro, una zona | db.t4g.micro, una zona | db.m6g.large, Multi-AZ |
| Alarma de conexiones a la BD | 64 | 64 | 700 |

### Configuración previa

1. Crear en AWS el proveedor OIDC de GitHub y un rol para GitHub Actions. Las plantillas están en `iac/iam/`. Hay que reemplazar `<AWS_ACCOUNT_ID>`, `<TF_STATE_BUCKET>` y los valores `OWNER` y `REPO` de `trust-policy.json`.
2. En GitHub, crear los environments `dev`, `qa`, `prod` y `aprobacion-prod`. En `aprobacion-prod` configurar los revisores que deben aprobar producción.
3. Definir las variables del repositorio:

| Variable | Uso |
|---|---|
| `AWS_REGION` | Región principal |
| `AWS_ROLE_ARN` | Rol que asume GitHub Actions por OIDC |
| `TF_STATE_BUCKET` | Bucket del estado de Terraform. El pipeline lo crea si no existe |
| `DOMINIO` | Dominio con zona en Route 53. Vacío usa la dirección de CloudFront |
| `ALERT_EMAILS` | Lista JSON de correos que reciben alarmas. Por defecto `[]` |
| `RESTAURAR_BD` | `true` solo mientras se usa la base restaurada. Por defecto `false` |

4. Opcional: el secreto `CLAVE_USUARIOS_DEMO` para crear los usuarios de demostración en Cognito.

### Pipeline

El archivo es `.github/workflows/github-actions-ReclutamientoMineria.yml`.

- **Se ejecuta** en cada push a `main`, `development`, `releases/**`, `feature/**` y `fix/**`, y en cada pull request hacia `development` o `main`.
- **Siempre valida:** pruebas del backend con cobertura mínima de 70 %, build del frontend, `terraform fmt` y `validate`, sintaxis del playbook de Ansible y pruebas de las políticas OPA.
- **Despliega** solo desde `releases/**` (qa) y `main` (prod). En `main` espera antes la aprobación del environment `aprobacion-prod`.
- **Pasos del despliegue:** plan de Terraform, revisión del plan con OPA, apply, imagen del backend a ECR, despliegue con Ansible por SSM (una instancia a la vez), frontend a S3 con invalidación de CloudFront y una comprobación final de la página y de `/api/health`.
- **OPA** detiene el despliegue antes del apply si el plan tiene una base de datos sin cifrar o pública, respaldos de menos de 7 días, clases de RDS o tipos de EC2 no permitidos, un puerto distinto de 443 abierto a internet, un bucket sin bloqueo de acceso público, una cola sin cifrar o una EC2 sin IMDSv2.

Flujo habitual: ramas `feature/*` o `fix/*` con pull request a `development`, rama `releases/*` desde `development` para qa, y pull request a `main` para producción.

### Probar Terraform sin AWS

```
terraform -chdir=iac/terraform fmt
terraform -chdir=iac/terraform init -backend=false
terraform -chdir=iac/terraform validate
```

### Otros workflows

- **Destruir Infraestructura** (`destruir.yml`): ejecución manual en Actions. Se elige el ambiente, se escribe `destroy` y se lanza desde la rama que corresponde (`development`, una `releases/*` o `main`).
- **Restaurar Base de Datos en Zona B** (`restaurar-bd.yml`): ejecución manual. La acción `restaurar` crea una base nueva en la zona B desde el último respaldo y apunta la aplicación a ella. La acción `volver` regresa a la principal. Antes hay que poner la variable `RESTAURAR_BD` del repositorio en el mismo valor que la acción.

## Capturas de pantalla

El repositorio no incluye capturas de la aplicación. Guardarlas en `docs/capturas/` y reemplazar estos marcadores:

> **Captura pendiente:** página de inicio, `docs/capturas/inicio.png`.
>
> **Captura pendiente:** listado de convocatorias, `docs/capturas/convocatorias.png`.
>
> **Captura pendiente:** panel de postulantes de la empresa, `docs/capturas/postulantes.png`.