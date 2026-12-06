# Changelog

All notable changes to **Helix Gallery** are recorded here, by version. This file is also the text of each GitHub Release, so it is written in English, for people who use the app.

Format inspired by [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/) — `MAJOR.MINOR.PATCH`.

## [Unreleased]
### Added
- **Helix Gallery as a photo picker:** it now shows up in Android's "Open from" list (Files app and other apps' pickers). Tapping it opens Helix Gallery's own gallery with an album filter so you can pick photos and videos; the app that asked gets only the ones you choose.
- **Photo editor, Mark up tab:** draw with a pen, highlight, blur or pixelate parts of a photo, or add text (tap to write, drag to move, tap again to edit), with adjustable size, a color palette, undo and redo. For blur and pixelate, the area you paint stays marked while your finger is down and is blurred when you lift it. Marks stay in place if you crop or rotate afterwards.
- "Copy text" in the photo viewer's menu: reads the text in a photo (such as a screenshot) on your device, shows it so you can select a part, and copies it all with one tap. Lines of the same paragraph are joined so sentences are not broken in the middle; the text appears in an editable box so you can fix mistakes before copying; a second button copies the text with the original line breaks (until you edit it). "Copy text from an area…" lets you drag a box over the part of the photo to read (the rest is ignored, and small areas are read at higher detail). When the first reading is empty or uncertain, or the photo is dark, it also reads a colour-inverted copy and keeps the more confident result (helps with light text on dark backgrounds). It works offline, nothing is saved or sent anywhere. The app now ships for 64-bit ARM (arm64-v8a) devices only, and the APK is about 4 MB larger because of the text recognition model.
- "Color picker" in the photo viewer's menu: move and zoom the photo under a circle at the center; a small pill at the bottom shows the color there as a hex code (for example #716E6F) and takes on that color. Tap the pill to copy the code. Dragging is gentle (and gets finer the more you zoom) and double-tap zooms in and out like in the photo viewer. It averages a few pixels around the center so photo grain does not change the result.
- Photos tab now opens with a row of story-style memory cards: "On this day" (years ago), quick albums (the folders with your newest photos) and Favorites. Everything is built from dates and folders already on the device; nothing is analysed. Tapping a card opens that day or album.

### Removed
- The Search tab. The bottom bar now has Photos and Albums only.

### Changed
- **Smarter thumbnail loading:** while you scroll, the photos just ahead (in the direction you are going) and a little behind are prepared before they reach the screen, and the ones far from the screen are simply dropped from memory. The memory used now follows your screen size instead of the library size, so a huge gallery behaves like a small one.
- **Thumbnails load once:** photo and video thumbnails now come from the thumbnail the system already keeps on disk and live in a larger memory cache (40% of the app's memory budget instead of Coil's default). Scrolling to the end of the library and back no longer re-decodes every photo, and when a thumbnail does leave the cache it comes back almost instantly.
- **Photo editor, crop:** the crop is now a free frame you drag and resize over the whole photo (free by default, or 1:1, 4:3, 3:4, 16:9 or 9:16). Picking a shape slides the frame to it and you can still move it, rotating turns the photo smoothly, and leaving the Crop tab closes the frame onto the photo with an animation. The zoom slider is gone (resize the frame instead). Sliders and filters now update instantly.
- The Photos tab is now one continuous grid: no date titles or select-period circles (the date shows on a pill at the top of the screen while you scroll); albums and collections keep them. The photos at the outer corners of the grid are rounded, like Google Photos.
- Pinching on the Photos tab only changes the number of columns; it no longer changes the layout used by albums. The "Photo layout" setting is now "Album layout".
- The memory cards stay in place while you select photos (taps are disabled meanwhile). "On this day" is skipped for years without a 29 February, and refreshes when the day changes.
- Edit tools can also be done without dragging, with screen reader actions (move up, move down, pin, remove).
- The date pill stays visible while you hold the fast-scroll handle.
- The Photos tab shows a date pill at the top of the screen while you scroll (or drag the fast-scroll handle), instead of the month balloon next to the handle.
- Editing the Albums tools now works by dragging: hold and drag a tool to reorder it; drag it into the top area to pin it or into the bottom one to remove it. The up/down and Unpin buttons are gone.
- The Photos and Albums tabs no longer show a title at the top; the Settings button stays in the corner.
- Photo details now slide up from the bottom pushing the photo up with them (like Google Photos), following your finger; drag down, tap the photo or go back to close.
- Pulling a photo up no longer opens the details while also switching to another photo: each gesture picks one direction at the start.
- The period select button on date titles is smaller, fainter and a bit farther from the fast-scroll handle.
- Panels are now smart panels only where there is a previous step to go back to; the rest stay independent panels.
- Selection actions in the gallery (share, favorite, move to vault, trash) now sit in a horizontal list at the bottom of the screen, like Google Photos, instead of behind a ⋮ button.
- Every date title now has a round button that selects (or unselects) that whole period.
- Date titles are shorter: today, yesterday and the last week show the day name; older dates look like "Sun., Nov. 15"; dates from another year also show the year.
- Panels with several steps are now one smart panel: choices and confirmations open inside the same panel with a back button, and the height adapts smoothly. "Add to" and "Empty trash" use it.
- The delete confirmation panel no longer has a back button, since there is nowhere to go back to.
- The vault is hidden from the Android recent-apps screen and from screenshots while it is open.
- Hold and slide to select now also works in the vault, with the same range selection as the gallery.
- Dragging the fast-scroll handle no longer fights the swipe between tabs: while your finger is on the handle, only vertical movement is accepted.
- **Vault selection** now works like the gallery's: floating selection bar, round check marks, and Restore / Delete at the bottom of the screen. Restore and Delete also appear inside an opened photo or video in the vault and in the trash.
- **Lock a photo without leaving it:** Add to → Vault (and "Move to vault" in the selection menu) now locks the photo right away with no password and no jump into the vault; a small message confirms it. The vault password is remembered by the app only for adding things; viewing the vault still needs the password or your fingerprint/PIN. (Until you open the vault once after updating, the old flow is used.)
- **Trash selection** shows Restore and Delete at the bottom of the screen; they are no longer in the ⋮ menu.
- **No reloading when you come back:** the gallery list stays in memory and keeps watching for changes while the app is open, so returning from another app no longer reloads everything.
- **Edit videos:** the Edit button now also works on videos — trim the clip, rotate, mute — and saves a copy.
- **New photos show up right away:** the gallery now watches images and videos live, so a new picture from another app appears without restarting.
- **Background music comes back:** playing a video pauses other media, and when the video pauses, ends or you leave it, the other player resumes.
- **Drag to select** now selects the whole range between where you started and where your finger is, like Google Photos; sliding back unselects.
- **Favorite heart** updates instantly and beats like BoomListener's.
- **Add to…** is a small panel: Album, a divider, then Vault.
- **Albums tools are editable:** tap the dotted "+" tile (Edit tools) to unpin, pin or reorder the shortcuts at the top.
- **Tabs are a swipeable carousel:** the page follows your finger and settles with the same motion as BoomListener's carousels.
- **Viewer bottom bar** has no grey background anymore: just the icons over the photo with a faint, transparent darkening behind them, like Google Photos. The ⋮ menu only lists what isn't already on the screen, and "Move to trash" is now just "Trash".
- **Swipe up on a photo** opens its details; double-tap zoom now glides toward the tapped point instead of jumping.
- **Add to…** (＋) button in the viewer, between Edit and Trash: add the item to the vault or copy it to another album.
- **Selection bar** works like BoomListener's: a floating bar with close, count, select all and a ⋮ menu with the actions, and it replaces the bottom navigation while you select (both animate in and out).
- **Confirmation panel** before moving to the trash or deleting, instead of the system's dialog.
- **Vault lock screen** redesigned (round password field with a show/hide eye button).
- **Switch tabs by swiping** sideways on Photos, Albums and Search.
- **Drag to select:** long-press a photo and, without lifting your finger, slide over others to select them too.
- **Smooth transitions everywhere:** any sudden change on screen now animates.
- **New app icon:** the Helix Nebula with its full glow and texture.
- **Top buttons float:** Settings and the ⋮ menu now sit in translucent circles over the page, like the back button, instead of scrolling with the title.
- **Readable text and icons:** text and icons that were drawn in pure black (for example the top buttons) now use the theme colors.
- **No more waiting on screen changes:** tapping or going back right after opening a screen responds immediately.
- **Settings reorganized:** a home with categories (Appearance, Gallery, System, About) that open their own pages, with choices as radio buttons instead of pop-up menus. Icons follow the same drawing style as the author's other apps.
- **Update notice** is now a bottom panel (download, remind later or skip this version), and Settings → System → Updates lets you pause or resume these notices.
- **About** shows the developer's GitHub photo, the version and build, project links and legal pages.
- **Tabs remember where you were:** Photos, Albums and Search keep their scroll position when you switch tabs or open a photo and come back. Tapping the open tab again scrolls it to the top.
- **Screen animations:** screens slide in and out following the direction (open or back), the previous screen steps back and fades, and the back gesture follows your finger with the same animation.
- **Fast-scroll handle no longer jumps:** its position is now measured in pixels per row, so dragging stays steady even with day/month headers between photo rows.
- **No bars stuck to the top:** screen titles now scroll away with the content and the buttons float over the page with a translucent background. The back button no longer covers titles in Settings.
- **Fast-scroll handle:** only the handle itself reacts to your finger; sliding along the track just scrolls the list, and the handle follows your finger from where it is, without jumping.

### Fixed
- Tapping the open tab to scroll back to the top could stop working after being used many times; it now keeps working.
- Scrolling to the top no longer stutters on the way: it jumps close to the top and animates the rest in one smooth move.
- Photo details showed no camera data when opened by pulling the photo up, and could show the data of another photo; they now always show the data of the photo on screen.
- The details panel is only as tall as its content, with no empty space below.
- The app crashed when the selection was cleared (by tapping the same period button or by any other way); fixed.
- The bottom selection panel no longer leaves a gap under it while it slides up.
- The details panel can now be dragged down from anywhere on it (when its content is at the top), not only from the handle.
- The fast-scroll handle could not be seen or used while photos were selected; it now stays clear of the selection bars.
- After leaving the app and coming back, the tabs could stay slightly shifted, showing a piece of the neighbouring tab; they now slide back into place.
- Videos stop as soon as you leave them (they kept playing for a few seconds during the closing animation).
- Drag to select works again.
- Vault: swipe sideways inside a photo or video to move to the next one, like in the gallery.
- Long-pressing a single photo no longer unselects it when you lift your finger.
- Playing a video now pauses music and other media playing on the phone.
- Videos: pressing play after the video ended restarts it, and rotating the screen no longer sends the video back to the start.
- Photos: layout changes happen only by pinching (the ⋮ button is gone), and the photos now slide into their new places instead of jumping.
- Viewer: the bottom bar now spans the screen with labeled actions (Share, Edit, Trash) like Google Photos, and Favorite moved to the top.
- Vault: opening a photo or video inside the vault no longer locks it (it showed a black screen and asked for the password again). The vault now locks only when you leave the app or the screen.

### Added
- **Empty trash** is available from the ⋮ menu inside the Trash.
- **Delete without asking is requested on first launch**, right after photo access (Settings → Gallery → Deleting lets you turn it off). The video progress bar now glides smoothly like BoomListener's, and the Albums screen has compact shortcuts above a grid of album cards.
- Settings → Gallery → Deleting: shortcut to allow "Delete without asking", so moving to trash and deleting no longer show Android's confirmation panel.
- **Photo editor:** open a photo, tap ⋮ → Edit to rotate, flip, crop (1:1, 4:3, 3:4, 16:9 or the original shape, with zoom), adjust brightness, contrast and color, or apply a filter. It saves a copy next to the original; the original never changes.
- **Backup:** in Settings → System, save all your photos and videos into one ZIP file in a place you pick (phone folder, SD card or a cloud app's folder), and restore from a ZIP later. Photos already in the gallery are skipped. Nothing is sent by the app.
- **Clean up:** in the Albums tab, review screenshots, large videos (100 MB or more) and exact duplicate photos, and move the ones you pick to the trash in one go. Duplicates are found by comparing the files' content on your device (the oldest copy of each is kept).
- **Vault:** keep private photos and videos in a password-protected ZIP file (AES-256) in the Documents/HelixGallery folder. You create the password once and it is shown a single time (there is no recovery). Open it with the password or with your fingerprint, face or phone PIN. Select photos in the gallery and tap the lock to move them in; originals are only deleted after they are safely stored. You can restore items to the gallery or delete them. After uninstalling the app, any ZIP app can open the file with your password.
- **Open with:** Helix Gallery now appears in the "Open with" list for photos and videos from other apps and opens them right away, with zoom for photos and controls for videos. Closing it takes you back to the app you came from.
- **First version of Helix Gallery:** a photo and video gallery for Android 12 and newer, in Material 3 Expressive, with the colors of the Helix Nebula. Everything stays on your device.
- **Photos tab:** all your photos and videos, newest first, with three layouts (regular, by day, by month), 3 to 5 columns and a fast-scroll handle that shows the month and year while you drag.
- **Albums tab:** your device folders, plus ready-made collections for favorites, videos, screenshots and the trash.
- **Viewer:** swipe between photos and videos, pinch or double-tap to zoom, play videos with the Media3 player, and see details (name, date, size, resolution, folder and camera data).
- **Select, share and clean up:** hold a photo to select several; share, favorite, move to the trash or restore them. Favorites and the trash are the Android system ones, so other gallery apps see them too.
- **Search:** find photos by file name, folder, type (photo, video, gif), year or month.
- **Settings:** theme (system, light, dark, AMOLED), optional wallpaper colors, layout and columns, update check and About (source code, license, privacy policy, terms).
- **Languages:** English, Portuguese and Spanish.
- **Pinch to resize the grid:** pinch on the Photos tab to change how many photos fit on screen, from by-day with 3 columns up to by-month.
- **Three-dots menus open as a bottom panel** (layouts on the photo lists, and share, favorite, details and trash in the viewer).
- **Video controls with the wavy progress bar:** play/pause, a progress bar that shows the time while you drag, and mute.
