# The bot of the Halation Discord server

A Cloudflare Worker in the Halation account. It costs nothing and runs all the time.

- `/download`, `/install`, `/help`, `/ticket`, `/status`, `/invite` for everyone, `/post` and `/greet` for the team.
- Halation Plus: `/link` with the code from the game connects a Discord account with a Minecraft account, `/unlink` takes that back. The bot makes the role "Halation Plus" once, without any rights, and knows it by its id afterwards, so it can be renamed and coloured. The team gives it to people by hand, the bot never does. It tells the cosmetics server right away when somebody gets or loses the role, and compares the whole list every half hour. Leaving the server ends the link.
- Private help: the button in #help, the one under an answer of `/help` and `/ticket` open a short form. The answers start a private thread in #help that only its writer and the team can see, with a ping for Developer, Moderator and Helper. One open ticket for each person. "Close ticket" locks it, nothing is deleted. #mod-log gets a line for each one opened and closed, and #transcripts, which only the team can see, a text file with everything that was written.
- Greets new members in #welcome and tells the team in #mod-log who came and went. `/greet` does it by hand for someone who joined while the bot was away.
- Looks at the GitHub releases every two minutes. A new one is announced in #announcements with a ping for "Update pings", and #changelog and #download follow by themselves, with a button for each Minecraft version.
- Keeps one designed post with a banner in each information channel: start here, rules, roles, help, download and so on. When a text in `cards.js` changes, it corrects its post after the next deploy instead of writing a new one.
- Hands out roles through the buttons in #roles. Roles for new Minecraft versions are made by the bot.

`bot.js` is the program, `tickets.js` the form and the thread of a ticket, `cards.js` holds the designed posts, `texts.js` everything else it says, `bot.test.js` the tests (`npm test`). The banners are in `pictures/discord` of the public repository.

## Putting it online

1. `wrangler deploy` in this folder, signed in to the Halation account. The cosmetics server in `wardrobe` has to be online before, because the bot uses its door `club`.
2. Once: `wrangler secret put DISCORD_TOKEN`, and paste the token from the bot's page in Discord's Developer Portal. It is never written down here.

The channels are found by the last part of their names, after the line, so `╭╴welcome` and `welcome` are the same to the bot. Change that part only together with `bot.js` and `cards.js`.

## Rights

The role of the bot needs Manage Threads, and Attach Files in #transcripts. On the bot's page in the Developer Portal two switches under "Privileged Gateway Intents" have to be on: Server Members for the greetings, and Message Content, or the transcripts are empty. In #help it may also send messages and create private threads, while members may only write inside their ticket. Whoever has Manage Threads there sees every ticket, so give it to nobody outside the team.

## Limits

The free plan of Cloudflare allows 13,000 GB-s a day for the whole account. Keeping the connection to Discord open uses about 10,800 of them, so there is room for this one bot and the cosmetics server, but not for a second one.
