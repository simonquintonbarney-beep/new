# My Location Log — free, offline-capable phone tracker

A simple Android app for tracking **your own phone's** location history,
even with zero internet/cell connectivity, so you have a trail of "last
known locations" if it's ever lost or stolen.

## How it works

1. **LocationTrackingService** runs as a foreground service and logs a GPS
   fix every 5–10 minutes to a local Room database. GPS itself doesn't
   need internet, so this keeps working completely offline.
2. **SyncWorker** is scheduled to run only when the device has connectivity
   (via WorkManager's network constraint). It uploads whatever built up
   locally while offline, so you can check the trail remotely once the
   phone reconnects.
3. **MainActivity** shows the logged history directly on the phone, and is
   where you grant location permissions and start tracking.

## Before it will build

You need [Android Studio](https://developer.android.com/studio) (free) —
that's the only real requirement, since it bundles the Android SDK. Steps:

1. Open this folder as a project in Android Studio.
2. Let Gradle sync (first sync downloads dependencies — needs internet once).
3. Connect your phone via USB with Developer Mode + USB debugging on, or
   use an emulator, and hit Run.
4. On first launch, tap **Start tracking** and grant the location
   permissions (including "Allow all the time" when Android asks about
   background location).

## Making the remote sync actually work (optional)

`SyncWorker.kt` has a stub where the upload happens. The easiest **free**
option is Firebase:

1. Create a free project at [firebase.google.com](https://firebase.google.com).
2. Add an Android app in that project with package name
   `com.example.locationtracker`, download `google-services.json`, and
   drop it into the `app/` folder.
3. Uncomment the Firebase lines in the two `build.gradle` files.
4. In `SyncWorker.uploadStub`, write each point to Firestore, e.g.
   `FirebaseFirestore.getInstance().collection("locations").add(point)`.
5. You can then check the trail from Firebase's console on any device,
   or build a tiny second screen/app that reads that same collection.

If you'd rather not touch Firebase, any free HTTP endpoint works the same
way — swap the stub for a POST request.

## Things to know

- **Android requires a visible notification** while a foreground location
  service runs — this is an OS-level rule for every app, not something
  this project can bypass. It's set to minimum importance so it's as
  unobtrusive as possible, but it will show if you pull down the
  notification shade.
- **Battery**: continuous background GPS uses meaningfully more battery.
  The 5–10 minute interval in `LocationTrackingService.kt` balances
  trail accuracy against battery drain — shorten it for a tighter trail,
  lengthen it to save power.
- **If the phone is fully offline the whole time it's lost**, you'll only
  see the trail once it's found and reconnects, or once it briefly gets
  any signal — there's no way to query a device that has zero
  connectivity, from any app.
- **Simpler built-in alternative**: Android already ships this exact
  capability for free — enable **Settings → Security → Find My Device**.
  It shows last known location, works the moment the phone gets any
  signal, and needs no coding. This project is worth it if you want
  more control over the logging interval, local history, or a custom
  backend.
