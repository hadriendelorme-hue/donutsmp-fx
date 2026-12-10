# DonutFX (Fabric 1.21.11)

Tiers (editable in config/donutfx.json):
  <1M simple card | 1M+ coin burst | 5M+ flash+shake+shockwave | 20M+ CRAZY (rainbow, fireworks, coin rain, beams,
  giant amount; ramps to max intensity at 50M)

Get the jar (no installs): push this folder to a GitHub repo -> Actions tab -> "build" -> Run workflow ->
download artifact "donutfx-jar" and use donutfx-1.0.0.jar (not the -sources one).
Or locally: JDK 21 + Gradle 8.14 -> `gradle build` -> build/libs/donutfx-1.0.0.jar

Install: jar + Fabric API (1.21.11) in .minecraft/mods
Test:  /donutfx test 500k | 5M | 25M | 50M   and   /donutfx test sale | order
Patterns: edit config/donutfx.json, then /donutfx reload
