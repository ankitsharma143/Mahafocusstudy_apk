# 📱 MahaFocusStudy — Android Studio Auto-Update APK Project

इस प्रोजेक्ट से बना **APK** एक बार किसी भी फोन में इंस्टॉल हो गया, तो उसके बाद आपको **दोबारा APK बनाने या अपडेट भेजने की ज़रूरत नहीं पड़ेगी**!
जब भी आप अपनी **GitHub Pages** पर `index.html` अपडेट करेंगे, हर फोन में ऐप खोलते ही (या नीचे खींचकर Refresh करते ही) नया अपडेट **अपने आप लाइव हो जाएगा**!

## 🚀 Android Studio से 2 मिनट में APK कैसे बनाएँ?
1. इस ZIP को अनज़िप करें और **Android Studio → Open** में `MahaFocusStudy_AndroidStudio` फोल्डर खोलें।
2. `app/src/main/java/com/mahafocusstudy/app/MainActivity.kt` खोलें और लाइन 29 पर `LIVE_APP_URL` में अपना असली **GitHub Pages URL** पेस्ट करें:
   ```kotlin
   private const val LIVE_APP_URL = "https://ankitsharma143.github.io/MahaStudyFocus/"
   ```
3. ऊपर मेनू में **Build → Build Bundle(s) / APK(s) → Build APK(s)** दबाएँ।
4. आपका `.apk` तैयार है (`app/build/outputs/apk/debug/app-debug.apk`) — किसी भी Android फोन पर शेयर और इंस्टॉल करें!

## ✨ इस APK में पहले से क्या-क्या चालू है?
- **Auto-Update from GitHub:** ऑनलाइन होने पर हमेशा ताज़ा GitHub फाइल लोड होती है (और ऑफलाइन होने पर कैश से खुलता है)।
- **Mic & Camera Support:** Voice Classroom, Oral Viva, Photo Scan और Copy Checker नेटिव परमिशन के साथ काम करते हैं।
- **PDF & File Picker:** PDF अपलोड और JSON Backup Restore सीधे फोन गैलरी/फ़ाइल मैनेजर से चलते हैं।
- **Hardware Back Button:** फोन का Back बटन दबाने पर ऐप के अंदर बैक होता है और Home पर **Exit (Yes / No)** खुलता है।
- **Native WhatsApp & Call:** Parent Report WhatsApp और Emergency Call (100/112) सीधे फोन के असली ऐप में खुलते हैं।
