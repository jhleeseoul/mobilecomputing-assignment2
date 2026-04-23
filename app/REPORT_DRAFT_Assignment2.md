# Assignment 2 Report Draft (Working Notes)

## 1) Implementation Environment

- IDE: Android Studio
- Language: Kotlin
- Build tool: Gradle (Kotlin DSL)
- minSdk: 24
- targetSdk: 36
- compileSdk: 36
- Device test target: Android phone with accelerometer + camera

---

## 2) Spec Checklist (Current Status)

### 2.1 Model Preparation

- [x] `activity_recognition_model.tflite` in `app/src/main/assets`
- [x] `classification_model.tflite` in `app/src/main/assets`
- [x] `activity_labels.txt`, `imagenet_labels.txt` in `app/src/main/assets`

### 2.2 Menu Screen

- [x] Main menu implemented
- [x] Two entry buttons:
  - ACTIVITY RECOGNITION
  - CLASSIFICATION

### 2.3 Human Activity Recognition

- [x] START button
- [x] END button
- [x] Real-time accelerometer capture
- [x] Sensor delay: `SENSOR_DELAY_UI`
- [x] Sliding window: 90 samples
- [x] Half overlap hop: 45 samples
- [x] TFLite inference for HAR model
- [x] Predicted label + confidence text
- [x] Real-time XYZ line chart (custom line chart via Compose Canvas)

### 2.4 Object Classification

- [x] Camera permission request flow
- [x] Continuous camera preview (CameraX Preview + ImageAnalysis)
- [x] CAPTURE button
- [x] Capture current frame from preview
- [x] Show captured image on screen
- [x] TFLite inference on each capture
- [x] Predicted label + confidence text
- [x] No runtime image file saving (memory only)
- [x] Orientation handling for captured frame (`rotationDegrees`)

### 2.5 Build Check

- [x] `:app:assembleDebug` successful

---

## 3) User Flow / UI Description Draft (Section 6.2)

### Main Menu

- Two buttons route to independent tasks:
  - Activity recognition page
  - Object classification page

### Activity Recognition Page

- `START`: register accelerometer listener and begin capture/inference.
- `END`: unregister listener, stop inference, and reset to idle state.
- Text areas:
  - current predicted activity label
  - confidence value
  - status/sampling metadata
- Chart area:
  - continuously updates x/y/z acceleration signals.

### Object Classification Page

- Continuous preview is visible immediately after camera permission is granted.
- `CAPTURE`: grabs current preview frame, displays captured image, runs inference, updates prediction/confidence.
- No image files are saved to disk during runtime.

---

## 4) Section 6.1 Draft Answer (Model Conversion Failure)

### Problematic line

```python
x = tf.sinh(x) / tf.cosh(x)
```

### Why it fails

- This introduces ops that are not reliably supported in standard TFLite conversion/runtime path for the given assignment TF range (`2.7.0` to `2.11.0`) without extra fallback handling.
- In practice, converter may fail or require unsupported/select ops.

### Recommended fix

- Replace with a TFLite-friendly equivalent tanh activation:

```python
x = tf.math.tanh(x)
```

or

```python
from tensorflow.keras.layers import Activation
x = Activation("tanh")(x)
```

Both preserve the intended nonlinearity while improving conversion compatibility.

---

## 5) Section 6.2 Draft Answer (Accuracy Drop After Deployment)

Two likely reasons:

1. **Input distribution mismatch between training and deployment**
   - HAR: device placement/orientation/noise and sampling timing differ from training dataset conditions.
   - Classification: captured frames differ in lighting, blur, background clutter, and framing.

2. **Preprocessing mismatch**
   - If runtime preprocessing (normalization, resize, channel ordering, time-window formatting) differs from training preprocessing, model confidence and accuracy degrade significantly.

---

## 6) Run Guide Draft

1. Open project in Android Studio.
2. Sync Gradle.
3. Connect device/emulator (camera + accelerometer available on physical device recommended).
4. Run app.
5. From menu, test:
   - Activity Recognition: START/END, prediction/confidence, chart update
   - Classification: grant camera permission, CAPTURE, prediction/confidence update

---

## 7) Real Device Test Checklist (Must Verify)

### 7.1 Pre-check

- [ ] Device has accelerometer sensor and camera.
- [ ] App installs and launches without crash.
- [ ] Model/label files are loaded successfully at runtime.

### 7.2 Navigation / Common UI

- [ ] Main menu shows two buttons: ACTIVITY RECOGNITION / CLASSIFICATION.
- [ ] Each button opens the correct screen.
- [ ] Back navigation returns to the menu screen.
- [ ] Repeated navigation does not crash/freeze.

### 7.3 HAR Functional Test

- [ ] Pressing START changes state to running.
- [ ] Sample counter increases continuously.
- [ ] Window counter increases (90/45 sliding window behavior).
- [ ] Prediction label updates while running.
- [ ] Confidence updates with valid values (no NaN/abnormal values).
- [ ] XYZ line chart updates in real time.
- [ ] Pressing END stops capture/inference immediately.
- [ ] END returns state/data display to idle/default.
- [ ] START again after END works correctly.

### 7.4 HAR Requirement Compliance

- [ ] Sensor delay setting is `SENSOR_DELAY_UI`.
- [ ] Sliding window uses 90 samples with 45-sample overlap.

### 7.5 Classification Functional Test

- [ ] Camera permission prompt appears on first access.
- [ ] After permission granted, preview starts automatically.
- [ ] CAPTURE captures the current preview frame every press.
- [ ] Captured image area updates after each CAPTURE.
- [ ] Prediction label updates after each CAPTURE.
- [ ] Confidence updates after each CAPTURE.
- [ ] CAPTURE disabled or guarded while inference is running.
- [ ] Continuous multiple captures (10+) run without crash/freeze.

### 7.6 Classification Requirement Compliance

- [ ] No captured image is saved to device storage/gallery at runtime.
- [ ] Preview is continuously updated without additional user action.
- [ ] Preview and captured image orientation are correct.

### 7.7 Permission / Lifecycle / Stability

- [ ] Permission denied path is handled without crash.
- [ ] App recovers correctly after permission is granted later.
- [ ] App foreground/background transition keeps stable behavior.
- [ ] No major lag/freezing during 3-5 minutes continuous test.

### 7.8 Evidence for Final Report

- [ ] Device info recorded (model, OS version).
- [ ] HAR screenshots captured (idle/running/result/chart).
- [ ] Classification screenshots captured (preview/captured/result).
- [ ] Permission flow screenshots captured (allow/deny).
- [ ] At least 2 failure/misclassification cases documented with possible causes.

---

## 8) Real Device Test Log Template

### 8.1 Test Device Info

- Device model:
- Android version:
- Build variant:
- Test date:

### 8.2 HAR Test Log

- START/END behavior:
- Sample/window counter behavior:
- Prediction/confidence behavior:
- Chart update behavior:
- Observed issue(s):

### 8.3 Classification Test Log

- Permission flow behavior:
- Preview behavior:
- CAPTURE + inference behavior:
- Orientation behavior:
- Observed issue(s):

### 8.4 Edge Case Log

- Denied permission case:
- Foreground/background transition case:
- Long-run stability case:

### 8.5 Final Summary

- Pass/Fail decision:
- Remaining known issues:
- Next fixes:
