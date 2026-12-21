End City Finder (Fabric, client-only)

COMO USAR ESTOS ARCHIVOS
1. Genera un proyecto base en https://fabricmc.net/develop/template (Minecraft 26.4.1, solo Java, sin Data Generation).
   Eso te da gradlew, build.gradle, gradle.properties y settings.gradle con las versiones correctas.
2. Copia dentro de ese proyecto:
   - src/main/java/com/example/endcityfinder/*.java
   - src/main/resources/fabric.mod.json (reemplaza el del template)
   - src/main/resources/assets/endcityfinder/lang/*.json
3. Borra las clases de ejemplo del template (ExampleMod, mixins) y su entrada en fabric.mod.json.
4. ./gradlew build  -> el jar queda en build/libs/

TECLAS (cambiables en Controles > Varios)
  K = activar/desactivar
  O = abrir menu de configuracion
