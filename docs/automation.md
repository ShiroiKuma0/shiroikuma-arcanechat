# 白い熊 ArcaneChat — what other 白い熊 apps may ask of it

Everything here is the fork's own; upstream ArcaneChat has none of it. The reasons and the history
of each part are in `CLAUDE.md` (customizations 14, 18, 21, 23 and 25).

## The provider — `content://shiroikuma.arcanechat.automation`

`ContentResolver.call` only. Every method answers a flat `Bundle` whose `result` is `OK…` or
`ERROR:<why>`; a refusal is returned, never thrown.

**Who may call.** Two checks, the same for every method (`AutomationProvider.call`):

1. the caller is one of the pinned sister apps — package name, calling uid and signing
   certificate must all match (`AutomationCallers`: 白い熊 応用管理, 白い熊 自由作業盤). The adb shell
   is not one of them: `adb shell content call …` answers `ERROR:caller not permitted:
   com.android.shell`;
2. the app's own switches (`AutomationAuth`): automation on (default), and the token only where
   「Use authorization token?」 is on (default off).

| method | what it does |
| --- | --- |
| `describe` | what an export would hold, without exporting |
| `export`, `import` | this app's state through a file descriptor (`fd`), as a foreground job |
| `cancel` | stops the running job |
| `screen_state` | which conversation is on the screen, as a link that opens it |

## `screen_state` — the conversation on the screen (since 2.69.0+003)

No argument, an empty `Bundle`. Asked by 白い熊 自由作業盤 at the moment of a screenshot.

While one conversation is in front:

| key | value |
| --- | --- |
| `result` | `OK` |
| `kind` | `conversation` |
| `title` | the conversation's name, as its title bar shows it |
| `url` | `shiroikuma-arcanechat://conversation/<profile>/<chat>` |

Nothing else. **No message text, no `words`, no address and no member.** The two numbers in the
link are the ones this installation keeps for the profile and the chat.

- The chat list, the settings, a profile, a call, the media view: `result` =
  `ERROR:no conversation on the screen`.
- A conversation with a **protected contact** (customization 14) — alone, or as a member of a
  group — answers `result` = `OK`, `private` = `true`, and nothing else: no title, no link.
- It answers from what is on the screen now and starts nothing. The screen is read on the main
  thread; after 1.5 s the answer is `ERROR:busy`.
- The link leads to the conversation, not to a message in it.

## The link — `shiroikuma-arcanechat://conversation/<profile>/<chat>`

Opened with `Intent(ACTION_VIEW, Uri.parse(url)).setPackage("shiroikuma.arcanechat")`; the
activity `.shiroikuma.SkOpenConversationActivity` is exported for it (`VIEW`, `DEFAULT`; not
`BROWSABLE`).

- It needs no token and no pinned caller, because it only OPENS: the conversation appears as after
  a tap on its notification, the profile switched where needed. Nothing is sent, changed or read
  out.
- A link whose profile or chat no longer exists — after a restore onto another phone the numbers
  may differ — opens the chat list. So does anything that is not such a link. Never a crash.
- The app has no lock of its own, so there is nothing to unlock first.

## The broadcasts

`.automation.StateExportReceiver` (export on command, `CANCEL_EXPORT`) and
`.automation.ProtectedContactsReceiver` (the list of protected contacts) keep their contracts as
described in `CLAUDE.md`, customizations 14, 18, 21 and 23.
