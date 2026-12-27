# The cosmetics server

Halation asks this small server what other players wear. It is not a Minecraft server, and no Minecraft server needs anything
for it. It is made for the free plan of Cloudflare Workers: `server.js` with one Durable Object that keeps the outfits.

## What it keeps

- The id of the Minecraft account and the outfit in short words, such as `head=CROWN cape=AURORA`. Deleted when "Others see
  mine" is switched off, or after 60 days without the player.
- Nothing else: no names, no logins, no pictures, and not where somebody plays. Internet addresses are only counted in memory for a
  minute, so that nobody can flood it.

Only the owner of an account can change its outfit. Mojang gives every game a key for a day or two, signed together with the id of
the account, for the chat of Minecraft servers. The game signs a greeting with it, and this server checks both. The login of the
player never comes here, and Mojang is not asked, because it does not answer Cloudflare. `mojang.js` holds Mojang's public keys. If
nobody can sign in any more, look there first.

Outfits are asked for by the first two signs of an id, so the
server does not learn who stands next to whom.

## Test

`npm test` needs Node 26 and installs nothing.

## Put it online

In this folder, with a Cloudflare account:

    npx wrangler login
    npx wrangler deploy

The address it prints goes into `ADDRESS` in `core/src/main/java/com/vinixy/vista/core/OutfitServer.java`. While that is empty
the mod sends nothing, and the menu says that the server is not open yet.

The free plan allows 100,000 questions a day. A player asks about three times a minute while others are around, so that is about
550 hours of play a day for everybody together. Over that, outfits stop until midnight UTC and nothing else happens.
