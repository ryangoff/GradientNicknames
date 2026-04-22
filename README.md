# GradientNick

Lightweight Paper plugin for gradient nicknames with DeluxeMenus-friendly commands.

## Features

- Config-based gradients and permissions
- `/gradientnick set <gradient> [nickname]`
- `/gradientnick raw <formatted nickname>`
- `/gradientnick clear`
- `/gradientnick list`
- Persists selections in `data.yml`
- Pushes the formatted nickname into Essentials when present
- Sets display name and tab list name directly so you are not limited by Essentials' normal `/nick` command length check
- Accepts raw formatted nicknames like `&#40AEC3&lG&#4DA3C3&lu&#5A98C3&ln`

## Build

```powershell
mvn package
```

Built jar:

```text
target/gradientnick-1.0.0.jar
```

## Permissions

- `gradientnick.use`
- `gradientnick.reload`
- `gradientnick.admin`
- `gradientnick.gradient.<id>`

## DeluxeMenus

An example menu file is included at:

```text
src/main/resources/deluxemenus-example.yml
```

Copy the generated plugin copy from your server's `plugins/GradientNick/deluxemenus-example.yml` into DeluxeMenus and adjust items/slots as needed.

## Essentials note

For best results, set Essentials `change-displayname: false` so Essentials does not fight this plugin for the player's display name.
