# Give out Play promo codes from a Google Sheet

Your codes go in a private Google Sheet. Each phone that taps "Get my code" in your app gets the next free one, and the Sheet marks it as given. It is free and needs no website, bot or server. It takes about ten minutes to set up, once.

This is the `codes` way of [kit-drops](../README.md#10-code-drops-drops). The pictures are drawings: Google's own screens have more on them, and their wording changes now and then.

**Is a Sheet right for your drop?** It suits small drops. Reinstalling the app, or a script, can take a second code, and Google runs at most 30 requests at the same moment for one account. For a big rush or valuable codes, use a bot or a page with a sign-in, and put its link in `claim`.

## 1. Get the codes from Play Console

Create the promotion in Play Console and download its CSV. Google gives 500 codes per app every quarter, for a paid app and its one-time products together, and each code works once.

Keep the CSV private. Never put codes in your app or in `drops.json`: anyone can read both.

## 2. Make the Sheet

1. Create a new, empty Google Sheet. Don't share it with anyone.
2. Choose **Extensions → Apps Script**.
3. Delete what is in the editor, paste all of [Code.gs](Code.gs), and save.
4. Go back to the Sheet and reload the page. After a few seconds there is a new menu, **Code drops**.
5. Choose **Code drops → 1. Set up the tabs**. Google asks for permission the first time. It also warns that the app isn't verified, because you just wrote it yourself: choose **Advanced**, then **Go to … (unsafe)**. The script only asks for this one Sheet. Choose the menu item again if nothing happened.

<img src="pictures/menu.png" width="560" alt="The Sheet with the Code drops menu open: Set up the tabs, Add codes from Play Console, Check this Sheet">

## 3. Fill in the drop

In the **Drops** tab, write the drop's `id`, `start` and `end`, the same text as in your `drops.json`. Times are in UTC. `end` may stay empty.

<img src="pictures/drops-tab.png" width="560" alt="The Drops tab: id winter, start 2026-12-20T14:00:00Z, end 2026-12-21T14:00:00Z">

The Sheet checks these times itself and gives nothing before `start`, whatever the app says. If you move the drop, change both places.

## 4. Add the codes

Choose **Code drops → 2. Add codes from Play Console…**, write the drop's id, choose the CSV, and press **Add codes**.

<img src="pictures/add-codes.png" width="360" alt="The Add codes window: the drop's id, the CSV file, or codes pasted one per line">

They appear in the **Codes** tab. "Given to" and "given at" fill in by themselves as people claim. To take a code back out, delete its row.

<img src="pictures/codes-tab.png" width="560" alt="The Codes tab: two codes given to a phone, two still free">

**3. Check this Sheet** says how many codes each drop has, when it runs in your own time zone, and what is wrong, such as a misspelt id.

## 5. Put it online

1. In the Apps Script editor, choose **Deploy → New deployment**, and the type **Web app**.
2. **Execute as: Me**. The script may read your Sheet; the people who claim never can.
3. **Who has access: Anyone**. Not "Anyone with a Google Account": your app doesn't sign in.
4. Press **Deploy** and copy the address. It ends in `/exec`.

<img src="pictures/deploy.png" width="400" alt="New deployment: Web app, execute as Me, who has access: Anyone">

Open the address in a private browser window. You should see `"status":"ok"`. A sign-in page means that step 3 is set wrong.

Put it in your file:

```json
{ "drops": [ { "id": "winter", "title": "Winter codes",
               "start": "2026-12-20T14:00:00Z", "end": "2026-12-21T14:00:00Z",
               "codes": "https://script.google.com/macros/s/…/exec" } ] }
```

`total` and `left` aren't needed: the Sheet counts them.

## 6. Try it before the day

Add a drop called `test` that started yesterday, with two made-up codes such as `TESTCODE0000000000001`. Then, with [Node](https://nodejs.org) on your computer:

```sh
node drops-sheet/test/live.mjs "https://script.google.com/macros/s/…/exec" test 3
```

Three pretend phones ask at the same moment for two codes. It checks that two get different codes, that the third is told they are gone, and that asking again gives the same code. With a drop that starts tomorrow, it checks that nothing is given early. Delete the test rows afterwards.

## Later on

- **Changed the script?** Choose **Deploy → Manage deployments → Edit → Version: New version**. The address stays the same. "New deployment" would give a new address.
- **Next drop:** a new row in Drops with a new id, and its codes. The address stays the same.
- **Stop now:** set the drop's `end` to a time that has passed. People who have a code still see it.
- **Something is wrong:** **Executions** in the Apps Script editor lists every request and error.

## What a phone sends

Only the drop's id and a random number that the app made for itself. The Sheet stores that number next to the code, so the same phone gets the same code again. It isn't the phone's own id, an account or an email address. Mention it in Play's Data safety form; the [main README](../README.md#10-code-drops-drops) says how.

## For your own server

Anything that answers the same way can stand in for the Sheet:

| Request | Answer |
| --- | --- |
| `GET ?drop=winter` | `{"total":50,"left":12}`, with `"status":"soon"` before the start and `"over"` after the end |
| `POST` with the form fields `drop` and `phone` | `{"code":"…"}`, or `{"status":"soon"}`, `"gone"`, `"over"`. Any other status, or an error, means "try again" |

Give the same `phone` the same code again, also after the end: an answer can get lost on the way.
