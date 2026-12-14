# Contributing

Thanks for wanting to help improve **Worklights**!

## Reporting bugs / requesting features

- Open an issue using the templates (Bug report / Feature request).
- Include your Minecraft / NeoForge version, the mod version and any relevant log lines
  (`logs/latest.log`, crash report).

## Development setup

Requirements:

- JDK 21
- Gradle is provided via the wrapper (`./gradlew`)

```bash
git clone git@github.com:NoirTiger/worklight-for-minecraft.git
cd worklight-for-minecraft
./gradlew build          # jar lands in build/libs/
./gradlew runClient      # dev client (opens the WorklightTest world if present)
./gradlew runServer
```

If you are behind a proxy, put the proxy settings in your **user-level**
`~/.gradle/gradle.properties` instead of the project file, e.g.:

```properties
systemProp.http.proxyHost=127.0.0.1
systemProp.http.proxyPort=7897
```

## Pull requests

- Keep changes focused; describe what and why in the PR.
- Run `./gradlew build` before submitting.
- Match the existing code style (Java 21, 4-space indent, existing naming conventions).
- If you change block state, models or textures, regenerate blockstates with the
  scripts under `tools/` or update the JSON by hand and check with `tools/check_models.ps1`.
