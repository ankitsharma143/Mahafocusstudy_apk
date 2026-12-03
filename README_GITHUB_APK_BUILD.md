# 🚀 GitHub से बिना Android Studio के APK कैसे बनाएँ? (GitHub Actions Auto-Build)

1. GitHub पर एक नई Public Repository बनाएँ (जैसे `MahaFocusStudy-APK`)।
2. इस ZIP को अनज़िप करें और `MahaFocusStudy_AndroidStudio` फोल्डर के अंदर की **सारी फाइलें और फोल्डर** (खासकर `.github/workflows/build-apk.yml`, `app/`, `build.gradle.kts`, `settings.gradle.kts`) सीधे Repository के Root में Upload कर दें।
3. अपलोड होते ही ऊपर **Actions** टैब खोलें — `Build MahaFocusStudy Android APK` अपने आप चलने लगेगा (2–3 मिनट लगेंगे)।
4. हरे टिक (✅) के बाद उस Run पर क्लिक करें और नीचे **Artifacts → MahaFocusStudy-APK** से अपनी तैयार **`MahaFocusStudy.apk`** डाउनलोड कर लें!
5. डाउनलोड की हुई `MahaFocusStudy.apk` को अपने `MahaStudyFocus` रेपो में `index.html` के साथ डाल दें—ताकि ऐप के Download और Share बटन से सीधे यही APK जाए!
