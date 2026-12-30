# Alba Animations (Forge 1.16.5)

Animaciones del jugador, solo de cliente (no hace falta en el servidor):
- **Caminata estilo trailer**: el torso queda recto; las piernas y los brazos se mueven con cadencia
  natural, los pies tocan el suelo y el cuerpo sube y baja al caminar.
- **Agacharse**: normal, con la reverencia de siempre (opcional: `wideCrouch=true` para agacharte con las
  piernas abiertas y el torso recto).
- **Vuelo creativo acostado**: el jugador vuela horizontal como Superman, con los brazos al frente,
  se inclina al subir o bajar y se ladea en las curvas.
- **Sentarse** (tecla G): te sientas en el suelo; muevete, salta o agachate para levantarte.
- **Cargar cofres** (con el mod Alba Carry): el jugador los lleva con ambos brazos al frente. Un bloque
  normal en la mano se sostiene como siempre, sin tapar la vista.
- **Escalar escaleras de pared (de mano)**: el cuerpo mira la pared, las manos suben alternadas arriba
  y los pies se apoyan en los peldanos. Al bajar la animacion va al reves y al parar queda quieto agarrado.
- **Tercera persona estilo joystick**: con WASD el personaje gira hacia donde lo mueves (S = se da la
  vuelta y camina hacia la camara) y la camara es libre con el mouse. La cabeza sigue la camara solo
  mientras queda a un angulo comodo; si la camara queda a la espalda del cuerpo, mira al frente. Solo visual.
- **Herramientas en la espalda**: tus armas y herramientas del hotbar que no tienes en la mano se
  ven en la espalda (en cruz) y en la cadera.

## Como obtener el .jar (sin instalar nada)
1. Crea un repositorio nuevo en github.com (privado o publico).
2. Sube TODO el contenido de esta carpeta. Si la carpeta oculta `.github` no se sube, abre la
   pestana **Actions > set up a workflow yourself**, pega el contenido de `.github/workflows/build.yml`
   y haz "Commit changes".
3. En **Actions** abre "Compilar mod" y espera ~3-5 minutos.
4. Baja el archivo `albaanim-mod` (adentro esta el .jar) y copialo a `.minecraft/mods`.

## Compilar en tu PC (opcional)
JDK 8 (Temurin 8) y en esta carpeta: `gradlew build`. El .jar queda en `build/libs/`.

## Teclas (se cambian en Controles > Alba Animations)
- **G**: sentarse / levantarse.
- **H**: activar / desactivar todas las animaciones.
- **Y**: activar / desactivar la tercera persona estilo joystick.

## Configuracion
`.minecraft/config/albaanim-client.toml`: activa o desactiva cada animacion y ajusta la intensidad
del balanceo (`walkIntensity`).
