[한국어](README.ko.md) | **English** — **reteclock v0.66.0** — [Pages](https://rubidus-api.github.io/reteclock_apk/) — [APK(Android 2.3+)](https://github.com/rubidus-api/reteclock_apk/releases/download/v0.66.0/reteclock-0.66.0.apk) · [ZIP(en)](https://github.com/rubidus-api/reteclock_apk/releases/download/v0.66.0/reteclock-manual-0.66.0-en-html.zip) · [ZIP(ko)](https://github.com/rubidus-api/reteclock_apk/releases/download/v0.66.0/reteclock-manual-0.66.0-ko-html.zip) · [PDF(en)](https://github.com/rubidus-api/reteclock_apk/releases/download/v0.66.0/reteclock-manual-0.66.0-en.pdf) · [PDF(ko)](https://github.com/rubidus-api/reteclock_apk/releases/download/v0.66.0/reteclock-manual-0.66.0-ko.pdf) · [F-Droid](https://f-droid.org/packages/com.reteclock/)

# ReteClock

<img src="docs/assets/icon.svg" alt="ReteClock icon" width="128" height="128" align="right"> Turn a spare Android phone into a bedside or desk clock. Read large digits from across the room, dim the display at bedtime, and see the date in the calendar you use. The clock works offline and needs no account.

[Homepage](https://rubidus-api.github.io/reteclock_apk/) · [User manual](https://rubidus-api.github.io/reteclock_apk/en/)

## Background

Turn a spare Android phone into a bedside or desk clock. Read large digits from across the room, dim the display at bedtime, and see the date in the calendar you use. The clock works offline and needs no account.

## Install and try the clock

ReteClock runs on Android 2.3 and later, with Android 4.4 KitKat as its reference platform. Install it from [F-Droid](https://f-droid.org/packages/com.reteclock/) or [GitHub Releases](https://github.com/rubidus-api/reteclock_apk/releases/latest), then open **ReteClock** from the app list. Turn the phone sideways to see hours and minutes on one line. Press and hold for settings, or tap the moon to dim the clock.

## Choose a clock face

Use large digits with a single date line, put the whole month beside the time, or display the clock over family photos. Choose portrait and landscape layouts separately. Rotate through a timed list or swipe to pick the next face.

These preset screenshots were taken on Android 4.4.2.

| Digital | Analog | Flip |
|---|---|---|
| **Clock**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/clock-wide.png" width="240" alt="Clock"> | **Station dial**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/station_dial-wide.png" width="240" alt="Station dial"> | **Flip desk**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/flip_desk-wide.png" width="240" alt="Flip desk"> |
| **Clock with month**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/clock_with_month-wide.png" width="240" alt="Clock with month"> | **Solo dial**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/solo_dial-wide.png" width="240" alt="Solo dial"> | **Flip almanac**<br><img src="https://rubidus-api.github.io/reteclock_apk/screenshots/skins/flip_almanac-wide.png" width="240" alt="Flip almanac"> |

[See the portrait layouts](https://rubidus-api.github.io/reteclock_apk/#features) · [Choose and edit layouts](docs/topics/layouts.md)

## How different traditions read the date and time

Read today's Hebrew date with a small Gregorian date alongside it, or open the thirteenth month of the Coptic calendar. The 16 calendars include the Julian calendar used by some Orthodox churches, the Thai Buddhist calendar, the Korean lunar calendar, and three Hijri reckonings: arithmetic, Umm al-Qura and MABIMS.

The clock also calculates sunrise, sunset and twilight for a city you choose. For Islamic prayer times, you can select a convention or adjust the dawn and dusk angles and the afternoon shadow length to match local practice. [Calendars and religious times](docs/topics/calendars.md)

I do not follow a particular religion, but I know many good people who put their faith into practice. I hope they can do good in God's name and live happy, peaceful lives alongside neighbours whose beliefs differ from their own.

## At night and at your desk

- **At bedtime**, set the brightness and sleep schedule. Burn-in protection gradually shifts the digits across the screen.
- **At your desk**, set work and rest intervals and mark each change with sound or vibration.
- **When changing phones**, transfer your settings and selected pictures, fonts and sounds in a ZIP file.

## Documentation and build

[Online manual](https://rubidus-api.github.io/reteclock_apk/en/) · [English PDF](https://rubidus-api.github.io/reteclock_apk/manual/reteclock-en.pdf) · [F-Droid build notes](docs/fdroid/README.md). With a JDK and Android SDK installed, run `sh scripts/build.sh --unsigned` to build the APK.

How-To Geek featured ReteClock and its burn-in protection while turning a Galaxy S8 into a bedside clock. [Read the article](https://www.howtogeek.com/old-android-phone-better-bedside-clock-than-smart-display/)

## Special thanks

Many people have put their effort into this app as it has grown.

Since the early days of development, xmha97 has reported countless bugs and suggested features drawn from using ReteClock day to day. Those reports helped me see the clock through the eyes of someone who lived with it. Thanks to you, xmha97, ReteClock became a much better product than I first imagined. [#23](https://github.com/rubidus-api/reteclock_apk/issues/23), [#27](https://github.com/rubidus-api/reteclock_apk/issues/27)

Here are others who have contributed a great deal. My heartfelt thanks also go to everyone I could not fit on this list.

- **LightBlackInfinitum** — Asked for custom TTF font support. [#6](https://github.com/rubidus-api/reteclock_apk/issues/6)
- **aknight2015** — Shared their tablet experience and requested a 12/24-hour choice. [#19](https://github.com/rubidus-api/reteclock_apk/issues/19), [#30](https://github.com/rubidus-api/reteclock_apk/issues/30)
- **zealstallion** — Requested 12-hour time and reported a crash when reordering the date. [#24](https://github.com/rubidus-api/reteclock_apk/issues/24), [#43](https://github.com/rubidus-api/reteclock_apk/issues/43)
- **leeyho** — Suggested timed layout changes and swiping to the next face. [#53](https://github.com/rubidus-api/reteclock_apk/issues/53), [#70](https://github.com/rubidus-api/reteclock_apk/issues/70)
- **DreamsCaffeines** — Suggested a time-only face and reported clipped AM/PM markers. [#31](https://github.com/rubidus-api/reteclock_apk/issues/31), [#35](https://github.com/rubidus-api/reteclock_apk/issues/35)
- **Reiju** — Requested a day/month/year date format. [#37](https://github.com/rubidus-api/reteclock_apk/issues/37)

## Copyright and license

[MIT License](LICENSE)
