# Squaremap Skins

![Screenshot](images/screenshot.png)

Extension for [squaremap](https://github.com/jpenilla/squaremap), Fabric mod inspired by the [squaremap-skins plugin](https://github.com/jpenilla/squaremap-addons/tree/master/addons/skins)

Made because [Cardboard](https://github.com/CardboardPowered/cardboard) is incompatible with the modpack i'm using (:

## How to use

First, install this mod.

Then in the squaremap config, change `heads-url` to the skins path.

i.e:

```yaml
heads-url: http://localhost:8080/skins/{name}.png
```

Be sure to replace `localhost:8080` with your public map url.

If you want to use different APIs for avatars and UUID converters change `avatar-url` or `name-to-uuid-url` in `squaremap/skins-config.yml`:

```yml
avatar-url: https://mc-heads.net/avatar/
name-to-uuid-url: https://api.mojang.com/users/profiles/minecraft/
```
