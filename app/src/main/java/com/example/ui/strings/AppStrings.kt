package com.example.ui.strings

import com.example.model.AppLanguage
import com.example.model.CreatorCategory

class AppStrings(val isHindi: Boolean) {
    val appName = if (isHindi) "क्रिएटरखोज" else "CreatorKhoj"
    val appSubtitle = if (isHindi) "अपने शहर के क्रिएटर्स को खोजें" else "Local Creator Discovery"
    val authHeadline = if (isHindi) "अपने आस-पास के लोकल क्रिएटर्स खोजें" else "Discover Local Creators Near You"
    val authDescription = if (isHindi) {
        "कटनी, जबलपुर, भोपाल, इंदौर और दिल्ली के यूट्यूबर्स, इंस्टाग्रामर्स और व्लॉगर्स से जुड़ें।"
    } else {
        "Connect with YouTubers, Instagrammers, and Vloggers across Katni, Jabalpur, Bhopal, Indore & Delhi."
    }
    val signInWithGoogle = if (isHindi) "Google से साइन इन करें" else "Sign in with Google"
    val continueAsGuest = if (isHindi) "अतिथि के रूप में जारी रखें (Guest)" else "Continue as Guest"

    val navExplore = if (isHindi) "खोजें" else "Explore"
    val navMap = if (isHindi) "मैप" else "Map"
    val navAddProfile = if (isHindi) "प्रोफ़ाइल" else "Add Profile"
    val navAccount = if (isHindi) "खाता" else "Account"

    val searchPlaceholder = if (isHindi) "शहर, इलाका या पिन कोड खोजें…" else "Search city, area, or PIN code…"
    val useMyLocation = if (isHindi) "मेरा वर्तमान स्थान उपयोग करें" else "Use My Current Location"
    val locationActive = if (isHindi) "नज़दीकी क्रिएटर्स" else "Nearby Active"
    val allCategories = if (isHindi) "सभी" else "All"
    val visitChannel = if (isHindi) "चैनल देखें" else "Visit Channel"
    val collaborate = if (isHindi) "कोलैब / संपर्क" else "Collaborate"
    val creatorsFound = if (isHindi) "क्रिएटर्स मिले" else "creators found"
    val kmAway = if (isHindi) "किमी दूर" else "km away"
    val noResultsTitle = if (isHindi) "कोई क्रिएटर नहीं मिला" else "No creators match your filter"
    val noResultsHint = if (isHindi) "शहर, पिन कोड या श्रेणी बदलकर देखें।" else "Try clearing your search or switching category tabs."
    val resetFilters = if (isHindi) "फ़िल्टर रीसेट करें" else "Reset Filters"

    val mapHint = if (isHindi) "पिन पर टैप करके क्रिएटर कार्ड देखें" else "Tap any pin on the map to preview creator"
    val viewOnMap = if (isHindi) "मैप पर" else "Map"

    val registerTitle = if (isHindi) "अपनी क्रिएटर प्रोफ़ाइल जोड़ें" else "Register Your Creator Profile"
    val editTitle = if (isHindi) "अपनी क्रिएटर प्रोफ़ाइल संपादित करें" else "Edit Your Creator Profile"
    val guestLockTitle = if (isHindi) "क्रिएटर के रूप में जुड़ें" else "Join CreatorKhoj as a Creator"
    val guestLockDesc = if (isHindi) {
        "अपनी प्रोफ़ाइल पब्लिश करने और लोकल ब्रांड्स व क्रिएटर्स से जुड़ने के लिए Google से साइन इन करें।"
    } else {
        "Sign in with Google to publish your creator profile on the map and receive collaboration requests."
    }
    val pickPhoto = if (isHindi) "फोटो चुनें" else "Pick Photo"
    val labelName = if (isHindi) "नाम / चैनल का नाम *" else "Creator / Channel Name *"
    val labelCategory = if (isHindi) "श्रेणी चुनें *" else "Category *"
    val labelCity = if (isHindi) "शहर *" else "City *"
    val labelArea = if (isHindi) "इलाका / मोहल्ला *" else "Area / Locality *"
    val labelPinCode = if (isHindi) "6-अंकीय पिन कोड *" else "6-Digit PIN Code *"
    val labelBio = if (isHindi) "बायो (हिंदी या अंग्रेज़ी में) *" else "Bio (English or Hindi) *"
    val labelFollowers = if (isHindi) "सब्सक्राइबर / फॉलोअर्स संख्या *" else "Subscribers / Followers Count *"
    val labelYoutube = if (isHindi) "YouTube चैनल लिंक" else "YouTube Channel URL"
    val labelInstagram = if (isHindi) "Instagram प्रोफ़ाइल लिंक" else "Instagram Profile URL"
    val labelContact = if (isHindi) "कोलैब हैंडल (जैसे @handle)" else "Collab Handle (e.g. @handle)"
    val saveProfile = if (isHindi) "प्रोफ़ाइल पब्लिश करें" else "Publish Profile"
    val updateProfile = if (isHindi) "प्रोफ़ाइल अपडेट करें" else "Update Profile"
    val deleteProfile = if (isHindi) "प्रोफ़ाइल हटाएं" else "Delete Profile"
    val profileSaved = if (isHindi) "आपकी क्रिएटर प्रोफ़ाइल सेव हो गई!" else "Creator profile published!"

    val darkModeLabel = if (isHindi) "डार्क मोड" else "Dark Mode"
    val languageLabel = if (isHindi) "भाषा (Language)" else "Language (भाषा)"
    val savedCollabNotes = if (isHindi) "भेजे गए कोलैब संदेश" else "Saved Collaboration Pitches"
    val signOut = if (isHindi) "साइन आउट करें" else "Sign Out"

    fun categoryLabel(category: CreatorCategory): String =
        if (isHindi) category.labelHi else category.pluralEn

    fun singleCategoryLabel(category: CreatorCategory): String =
        if (isHindi) category.labelHi else category.firestoreValue

    companion object {
        fun forLanguage(language: AppLanguage): AppStrings =
            AppStrings(isHindi = language == AppLanguage.HI)
    }
}
