# Configuracion local de la instancia (no va al repositorio).
# La URI de la base de datos llega como variable de entorno desde "docker run".
import os

SQLALCHEMY_DATABASE_URI = os.environ.get(
    "DATABASE_URI",
    "mysql+pymysql://amigosuser:amigospass@basedatos/amigosdb",
)
SECRET_KEY = os.environ.get("SECRET_KEY", "clave-solo-para-desarrollo")
