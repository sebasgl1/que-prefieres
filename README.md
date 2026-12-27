# ¿Qué prefieres?

Juego de grupo para Android, en español, para jugar sin internet con un solo celular. La última versión está en [Releases](../../releases/latest).

## Perfiles del parche

1. Armen un grupo. Queda guardado, y en cada partida se enciende o se apaga a quien juega (mínimo 3).
2. Cada uno apuesta en secreto quién va a sacar más de cada cosa: aventura, corazón, relajo…
3. Responden 15 preguntas (o 10 en la corta) pasando el celular.
4. Se revela quién sacó más de cada cosa, quién acertó y la ficha de cada persona.

| Parte de la ficha | De dónde sale |
|---|---|
| Cinco rasgos | Inspirados en los Big Five. Cada pregunta suma a un lado de un rasgo |
| Tipo de cuatro letras | Cuatro de los cinco rasgos (la intensidad no tiene letra) |
| Signo | El signo cuya fama se parece más a los cinco rasgos, sin mirar la fecha de nacimiento |
| Lo que mueve a la persona | Los cuatro grupos de valores de Schwartz: novedad, tranquilidad, logro y gente |

Los perfiles suman todas las partidas y son provisionales hasta la tercera. Es un juego, no un test psicológico. Todo se guarda solo en el celular. El internet se usa únicamente al tocar "Buscar actualización".

Si dos personas empatan en un rasgo, gana quien dio las respuestas menos comunes del grupo. Si todos quedan iguales, esa apuesta no cuenta.

## Modo rápido

- **Votación:** cómo se divide el grupo, con nombres o anónima.
- **¿Qué elegiría…?:** uno escoge en secreto y los demás adivinan, también en secreto.
- 290 preguntas en 9 categorías (Picante viene apagada), favoritas y preguntas propias.

## Las preguntas

Las de perfiles están en [`perfil.json`](app/src/main/assets/perfil.json): `r` es el rasgo, `a` la opción que suma al lado alto, `b` la del lado bajo, y `va` y `vb` el valor de cada una (opcional). Las del modo rápido están en [`preguntas.json`](app/src/main/assets/preguntas.json).

## Compilar

Subir código no compila nada. Para sacar una versión: **Actions → Compilar APK → Run workflow**. Corre las pruebas y publica el APK en Releases. Antes hay que subir `versionCode` y `versionName` en `app/build.gradle.kts` y escribir los cambios en `NOVEDADES.md`.

## Créditos

Letra de títulos: [Lilita One](https://fonts.google.com/specimen/Lilita+One), con licencia SIL Open Font License ([texto](licencias/LilitaOne-OFL.txt)).
