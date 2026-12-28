package com.veer.kids

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ExifInterface
import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Build
import android.os.Environment
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.animation.OvershootInterpolator
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class MainActivity : Activity() {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var toneGen: ToneGenerator? = null

    private var isEnglish = false
    private var currentTab = 0
    private var currentLearnSubTab = 0
    private var currentPlaySubTab = 0
    private var currentStorySubTab = 0
    private var pendingPhotoKey: String? = null
    private var pendingRecordKey: String? = null
    private var pendingAudioKey: String? = null
    private var recordingVoiceKey: String? = null
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null

    private lateinit var langToggleBtn: TextView
    private lateinit var starBadgeBtn: TextView
    private lateinit var confettiView: ConfettiView
    private val tabButtons = mutableListOf<LinearLayout>()
    private val tabIconPills = mutableListOf<TextView>()
    private val tabLabelsText = mutableListOf<TextView>()
    private lateinit var contentFrame: FrameLayout
    private lateinit var quizPromptText: TextView
    private lateinit var quizFeedbackText: TextView
    private var targetColorIndex = 0
    private var activeWaveView: MusicWaveView? = null
    private var lastAwardedMsg: String = ""
    private val tabColors = listOf("#0284C7", "#14B8A6", "#F59E0B", "#EC4899", "#6366F1")
    private val tabEmojis = listOf("👦", "👨‍👩‍👧", "🦁", "🎮", "🎵")

    private val dp by lazy { resources.displayMetrics.density }
    private fun Int.dp() = (this * dp).toInt()

    companion object {
        private const val PREFS = "veer_prefs"
        private const val KEY_ADDRESS = "home_address"
        private const val KEY_FAMILY = "family_members_json"
        private const val KEY_STARS = "star_count"
        private const val REQ_PICK_PHOTO = 202
        private const val REQ_RECORD_AUDIO = 203
        private const val REQ_PICK_AUDIO = 204
    }

    private data class LearnCard(
        val emoji: String,
        val title: String,
        val mrSpeech: String,
        val enSpeech: String,
        val bgHex: String,
        val photoKey: String? = null
    )

    private data class FamilyMember(
        val id: String,
        val relation: String,
        val name: String,
        val emoji: String,
        val photoKey: String
    )

    private data class ColorItem(
        val mrName: String,
        val enName: String,
        val hex: String
    )

    private data class StoryItem(
        val emoji: String,
        val mrTitle: String,
        val enTitle: String,
        val mrText: String,
        val enText: String,
        val bgHex: String
    )

    private data class PoemItem(
        val emoji: String,
        val title: String,
        val lines: String,
        val speechText: String,
        val bgHex: String,
        val rawResName: String? = null
    )

    private data class AnimalQuizItem(
        val id: String,
        val emoji: String,
        val mrName: String,
        val enName: String,
        val mrSound: String,
        val enSound: String,
        val bgHex: String
    )

    private data class ShapeQuizItem(
        val id: String,
        val mrName: String,
        val enName: String,
        val colorHex: String,
        val bgHex: String
    )

    private data class StickerReward(
        val starsRequired: Int,
        val emoji: String,
        val mrTitle: String,
        val enTitle: String,
        val bgHex: String
    )

    private data class DrawingStencil(
        val id: String,
        val mrLabel: String,
        val enLabel: String,
        val glyph: String
    )

    private val animalQuizItems = listOf(
        AnimalQuizItem("dog", "🐶", "कुत्रा", "Dog", "भो भो", "Woof Woof", "#FED7AA"),
        AnimalQuizItem("cat", "🐱", "मांजर", "Cat", "म्याऊँ म्याऊँ", "Meow Meow", "#FBCFE8"),
        AnimalQuizItem("cow", "🐄", "गाय", "Cow", "हम्मा", "Moo Moo", "#DDD6FE"),
        AnimalQuizItem("lion", "🦁", "सिंह", "Lion", "गर्जना", "Roar Roar", "#FDE68A"),
        AnimalQuizItem("duck", "🦆", "बदक", "Duck", "क्वॅक क्वॅक", "Quack Quack", "#BAE6FD"),
        AnimalQuizItem("sheep", "🐑", "मेंढी", "Sheep", "बॅ बॅ", "Baa Baa", "#E0E7FF"),
        AnimalQuizItem("frog", "🐸", "बेडूक", "Frog", "डराव डराव", "Ribbit Ribbit", "#BBF7D0"),
        AnimalQuizItem("bird", "🐦", "चिमणी", "Bird", "चिव चिव", "Chirp Chirp", "#FEF08A")
    )

    private val shapeQuizItems = listOf(
        ShapeQuizItem("circle", "वर्तुळ", "Circle", "#EF4444", "#FEE2E2"),
        ShapeQuizItem("square", "चौकोन", "Square", "#3B82F6", "#DBEAFE"),
        ShapeQuizItem("triangle", "त्रिकोण", "Triangle", "#22C55E", "#DCFCE7"),
        ShapeQuizItem("star", "तारा", "Star", "#F59E0B", "#FEF3C7"),
        ShapeQuizItem("heart", "हृदय", "Heart", "#EC4899", "#FCE7F3")
    )

    private val countEmojis = listOf("🍎", "⭐", "🎈", "🐥", "🥭", "🚗")
    private val mrDigits = listOf("०", "१", "२", "३", "४", "५")

    private val drawingStencils = listOf(
        DrawingStencil("none", "कोरा", "None", ""),
        DrawingStencil("A", "A", "A", "A"),
        DrawingStencil("B", "B", "B", "B"),
        DrawingStencil("C", "C", "C", "C"),
        DrawingStencil("V", "V", "V", "V"),
        DrawingStencil("अ", "अ", "अ", "अ"),
        DrawingStencil("आ", "आ", "आ", "आ"),
        DrawingStencil("क", "क", "क", "क"),
        DrawingStencil("१", "१", "1", "१"),
        DrawingStencil("२", "२", "2", "२"),
        DrawingStencil("star", "⭐", "⭐", "⭐"),
        DrawingStencil("heart", "❤️", "❤️", "❤️")
    )

    private val stickerRewards = listOf(
        StickerReward(1, "⭐", "पहिला तारा", "First Star", "#FEF08A"),
        StickerReward(5, "🦁", "शूर सिंह", "Brave Lion", "#FED7AA"),
        StickerReward(10, "🎨", "छोटा चित्रकार", "Little Artist", "#FBCFE8"),
        StickerReward(15, "🚂", "रेल्वे ड्रायव्हर", "Train Driver", "#BAE6FD"),
        StickerReward(20, "🎵", "गाण्याचा स्टार", "Music Star", "#DDD6FE"),
        StickerReward(30, "👑", "सुपरस्टार वीर", "Superstar Veer", "#BBF7D0")
    )

    private val cardColors = listOf(
        "#FCE7F3", "#DBEAFE", "#FFE4E6", "#F3E8FF",
        "#DCFCE7", "#FEF08A", "#FFEDD5", "#BAE6FD"
    )

    private val animalCards = listOf(
        LearnCard("🦁", "सिंह • Lion", "वीर, हा सिंह आहे! जंगलाचा राजा!", "Veer, this is a Lion! King of the jungle! Roar!", "#FDE68A"),
        LearnCard("🐘", "हत्ती • Elephant", "हा मोठा हत्ती दादा आहे! सोंड हलवतो!", "This is a big Elephant! Look at his long trunk!", "#BFDBFE"),
        LearnCard("🐶", "कुत्रा • Dog", "हा गोड कुत्रा आहे! भो भो!", "This is a cute Dog! Woof woof!", "#FED7AA"),
        LearnCard("🐱", "मांजर • Cat", "ही छान मांजर आहे! म्याऊँ म्याऊँ!", "This is a lovely Cat! Meow meow!", "#FBCFE8"),
        LearnCard("🐄", "गाय • Cow", "ही गाय आहे वीर! ती दूध देते!", "This is a Cow Veer! Moo moo!", "#DDD6FE"),
        LearnCard("🦋", "फुलपाखरू • Butterfly", "छान रंगीत फुलपाखरू! उडतं आकाशात!", "Pretty colorful Butterfly! Flying high!", "#FFEDD5"),
        LearnCard("🍎", "सफरचंद • Apple", "लाल लाल सफरचंद! गोड आणि ताजे!", "Red red Apple! Sweet and yummy!", "#FECACA"),
        LearnCard("🍌", "केळं • Banana", "पिवळं पिवळं केळं! खूप छान!", "Yellow Banana! Healthy and tasty!", "#FEF08A"),
        LearnCard("🚗", "गाडी • Car", "झूम झूम गाडी आली वीर! पीप पीप!", "Zoom zoom Car! Beep beep!", "#BAE6FD"),
        LearnCard("🚂", "रेल्वे • Train", "छुक छुक रेल्वे गाडी चालली!", "Choo choo Train is coming!", "#A7F3D0"),
        LearnCard("🌸", "फूल • Flower", "छान सुगंधी फूल!", "Pretty colorful Flower!", "#DCFCE7"),
        LearnCard("🌙", "चांदोबा • Moon", "चांदोबा मामा आकाशात चमकत आहे!", "Look at the bright Moon in the sky!", "#E0E7FF"),
        LearnCard("🦜", "पोपट • Parrot", "हा हिरवा पोपट आहे!", "This is a green Parrot!", "#BBF7D0"),
        LearnCard("🦚", "मोर • Peacock", "हा सुंदर मोर आहे!", "This is a beautiful Peacock!", "#BAE6FD"),
        LearnCard("🐓", "कोंबडा • Rooster", "कोंबडा आरवतो, कुकूचकू!", "The Rooster says cock-a-doodle-doo!", "#FED7AA"),
        LearnCard("🐦", "चिमणी • Sparrow", "चिमणी चिव चिव करते!", "The Sparrow says chirp chirp!", "#FEF08A"),
        LearnCard("🦆", "बदक • Duck", "बदक क्वॅक क्वॅक करतं!", "The Duck says quack quack!", "#DBEAFE"),
        LearnCard("🦉", "घुबड • Owl", "हे घुबड आहे! हू हू!", "This is an Owl! Hoot hoot!", "#DDD6FE")
    )

    private val mrLetters = listOf(
        LearnCard("🍍", "अ - अननस", "अ अननस!", "A for Ananas!", "#FEF08A"),
        LearnCard("🥭", "आ - आंबा", "आ आंबा! गोड गोड आंबा!", "Aa for Mango!", "#FDE68A"),
        LearnCard("🏢", "इ - इमारत", "इ इमारत!", "E for Imarat!", "#DBEAFE"),
        LearnCard("🍋", "ई - ईडलिंबू", "ई ईडलिंबू!", "Ee for Lemon!", "#D9F99D"),
        LearnCard("🐭", "उ - उंदीर", "उ उंदीर मामा!", "U for Mouse!", "#E2E8F0"),
        LearnCard("🎋", "ऊ - ऊस", "ऊ ऊस!", "Oo for Sugarcane!", "#BBF7D0"),
        LearnCard("🪷", "क - कमळ", "क कमळ! सुंदर फूल!", "Ka for Lotus!", "#FBCFE8"),
        LearnCard("🖍️", "ख - खडू", "ख खडू!", "Kha for Chalk!", "#FED7AA"),
        LearnCard("🙏", "ग - गणपती", "ग गणपती बाप्पा मोरया!", "Ga for Ganpati Bappa!", "#FECACA"),
        LearnCard("🏠", "घ - घर", "घ घर! आपलं गोड घर!", "Gha for Home!", "#DDD6FE")
    )

    private val enLetters = listOf(
        LearnCard("🍎", "A - Apple", "ए फॉर ॲपल, सफरचंद!", "A for Apple!", "#FECACA"),
        LearnCard("⚽", "B - Ball", "बी फॉर बॉल, चेंडू!", "B for Ball!", "#FED7AA"),
        LearnCard("🐱", "C - Cat", "सी फॉर कॅट, मांजर!", "C for Cat! Meow!", "#FBCFE8"),
        LearnCard("🐶", "D - Dog", "डी फॉर डॉग, कुत्रा!", "D for Dog! Woof!", "#FDE68A"),
        LearnCard("🐘", "E - Elephant", "ई फॉर एलिफंट, हत्ती!", "E for Elephant!", "#BFDBFE"),
        LearnCard("🐟", "F - Fish", "एफ फॉर फिश, मासा!", "F for Fish!", "#BAE6FD"),
        LearnCard("🍇", "G - Grapes", "जी फॉर ग्रेप्स, द्राक्षे!", "G for Grapes!", "#DDD6FE"),
        LearnCard("🏠", "H - House", "एच फॉर हाऊस, घर!", "H for House!", "#BBF7D0"),
        LearnCard("🍦", "I - Ice Cream", "आय फॉर आईस्क्रीम!", "I for Ice Cream!", "#FCE7F3"),
        LearnCard("🃏", "J - Joker", "जे फॉर जोकर!", "J for Joker!", "#FEF08A"),
        LearnCard("🪁", "K - Kite", "के फॉर काईट, पतंग!", "K for Kite!", "#A7F3D0"),
        LearnCard("🦁", "L - Lion", "एल फॉर लायन, सिंह!", "L for Lion! Roar!", "#FDE68A"),
        LearnCard("🌙", "M - Moon", "एम फॉर मून, चांदोबा!", "M for Moon!", "#E0E7FF"),
        LearnCard("🪺", "N - Nest", "एन फॉर नेस्ट, घरटे!", "N for Nest!", "#FED7AA"),
        LearnCard("🍊", "O - Orange", "ओ फॉर ऑरेंज, संत्रे!", "O for Orange!", "#FFEDD5"),
        LearnCard("🦜", "P - Parrot", "पी फॉर पॅरट, पोपट!", "P for Parrot!", "#BBF7D0"),
        LearnCard("👑", "Q - Queen", "क्यू फॉर क्वीन, राणी!", "Q for Queen!", "#FBCFE8"),
        LearnCard("🐰", "R - Rabbit", "आर फॉर रॅबिट, ससा!", "R for Rabbit!", "#FCE7F3"),
        LearnCard("☀️", "S - Sun", "एस फॉर सन, सूर्य!", "S for Sun!", "#FEF08A"),
        LearnCard("🚂", "T - Train", "टी फॉर ट्रेन, रेल्वे!", "T for Train! Choo choo!", "#A7F3D0"),
        LearnCard("☂️", "U - Umbrella", "यू फॉर अम्ब्रेला, छत्री!", "U for Umbrella!", "#DDD6FE"),
        LearnCard("🚐", "V - Veer & Van", "व्ही फॉर वीर आणि व्हॅन!", "V for Veer and Van!", "#BFDBFE"),
        LearnCard("⌚", "W - Watch", "डब्ल्यू फॉर वॉच, घड्याळ!", "W for Watch!", "#E2E8F0"),
        LearnCard("🎶", "X - Xylophone", "एक्स फॉर झायलोफोन!", "X for Xylophone!", "#FECACA"),
        LearnCard("🐃", "Y - Yak", "वाय फॉर याक!", "Y for Yak!", "#FED7AA"),
        LearnCard("🦓", "Z - Zebra", "झेड फॉर झेब्रा!", "Z for Zebra!", "#E0E7FF")
    )

    private val numberCards = listOf(
        LearnCard("1️⃣", "१ • One", "१, एक!", "One! 1!", "#FECACA"),
        LearnCard("2️⃣", "२ • Two", "२, दोन!", "Two! 2!", "#FED7AA"),
        LearnCard("3️⃣", "३ • Three", "३, तीन!", "Three! 3!", "#FEF08A"),
        LearnCard("4️⃣", "४ • Four", "४, चार!", "Four! 4!", "#BBF7D0"),
        LearnCard("5️⃣", "५ • Five", "५, पाच!", "Five! 5!", "#BAE6FD"),
        LearnCard("6️⃣", "६ • Six", "६, सहा!", "Six! 6!", "#DDD6FE"),
        LearnCard("7️⃣", "७ • Seven", "७, सात!", "Seven! 7!", "#FBCFE8"),
        LearnCard("8️⃣", "८ • Eight", "८, आठ!", "Eight! 8!", "#FDE68A"),
        LearnCard("9️⃣", "९ • Nine", "९, नऊ!", "Nine! 9!", "#A7F3D0"),
        LearnCard("🔟", "१० • Ten", "१०, दहा! शाब्बास वीर!", "Ten! 10! Great job Veer!", "#E0E7FF"),
        LearnCard("11", "११ • Eleven", "११, अकरा!", "Eleven! 11!", "#FECACA"),
        LearnCard("12", "१२ • Twelve", "१२, बारा!", "Twelve! 12!", "#FED7AA"),
        LearnCard("13", "१३ • Thirteen", "१३, तेरा!", "Thirteen! 13!", "#FEF08A"),
        LearnCard("14", "१४ • Fourteen", "१४, चौदा!", "Fourteen! 14!", "#BBF7D0"),
        LearnCard("15", "१५ • Fifteen", "१५, पंधरा!", "Fifteen! 15!", "#BAE6FD"),
        LearnCard("16", "१६ • Sixteen", "१६, सोळा!", "Sixteen! 16!", "#DDD6FE"),
        LearnCard("17", "१७ • Seventeen", "१७, सतरा!", "Seventeen! 17!", "#FBCFE8"),
        LearnCard("18", "१८ • Eighteen", "१८, अठरा!", "Eighteen! 18!", "#FDE68A"),
        LearnCard("19", "१९ • Nineteen", "१९, एकोणीस!", "Nineteen! 19!", "#A7F3D0"),
        LearnCard("20", "२० • Twenty", "२०, वीस! खूप छान वीर!", "Twenty! 20! Superstar Veer!", "#E0E7FF")
    )

    private val quizColors = listOf(
        ColorItem("लाल", "Red", "#EF4444"),
        ColorItem("निळा", "Blue", "#3B82F6"),
        ColorItem("पिवळा", "Yellow", "#FACC15"),
        ColorItem("हिरवा", "Green", "#22C55E"),
        ColorItem("केशरी", "Orange", "#F97316"),
        ColorItem("जांभळा", "Purple", "#A855F7"),
        ColorItem("गुलाबी", "Pink", "#EC4899"),
        ColorItem("पांढरा", "White", "#FFFFFF"),
        ColorItem("काळा", "Black", "#111827"),
        ColorItem("तपकिरी", "Brown", "#92400E"),
        ColorItem("आकाशी", "Sky Blue", "#38BDF8"),
        ColorItem("राखाडी", "Grey", "#6B7280")
    )

    private val stories = listOf(
        StoryItem(
            "🎁",
            "हर्षा आत्याचं सरप्राईज",
            "Harsha Attya's Surprise",
            "आज वीर खूप खुश होता! कारण लाडकी हर्षा आत्या वीरसाठी गोड खाऊ आणि सुंदर खेळणी घेऊन आली! हर्षा आत्याने वीरला खूप लाड केले आणि मम्मी, पप्पा व धानीसोबत सर्वांनी छान मज्जा केली!",
            "Veer was super happy today! Loving Harsha Attya brought yummy treats and fun toys for Veer! Harsha Attya hugged Veer and everyone, Mummy, Pappa, and Dhani had a wonderful time together!",
            "#FFE4E6"
        ),
        StoryItem(
            "🎈",
            "वीर आणि धानीची मज्जा",
            "Veer and Dhani's Fun",
            "रविवारचा दिवस होता! वीरच्या घरी गोड धानी ताई आली! वीर आणि धानीने मिळून रंगीत फुगे उडवले आणि खेळण्यांचा मोठा किल्ला बनवला. मम्मीने दोघांनाही गोड खाऊ दिला आणि छान गाणी गायली!",
            "It was a happy Sunday! Sweet Dhani came to Veer's home! Veer and Dhani played with colorful balloons and built a big toy castle. Mummy gave them yummy treats and sang lovely songs!",
            "#FFEDD5"
        ),
        StoryItem(
            "🌴",
            "वीर आणि श्रीवर्धनचा समुद्र",
            "Veer's Trip to Shrivardhan",
            "सुट्टीमध्ये छोटा वीर, मम्मी आणि पप्पा आपल्या गावी भट्टीचा माळ, श्रीवर्धन, रायगडला गेले! तिथे निळा निळा समुद्र, मऊ वाळूचे किल्ले आणि उंच नारळाची झाडे होती. वीरने वाळूत सुंदर किल्ला बनवला आणि गोड नारळपाणी प्यायले!",
            "During holidays, little Veer, Mummy and Pappa went to their village Bhatti Cha Mal in Shrivardhan, Raigad! There was a big blue sea, tall coconut trees, and soft sand. Veer built a sand castle and drank sweet coconut water!",
            "#A7F3D0"
        ),
        StoryItem(
            "🐰",
            "वीर आणि छोटा ससा",
            "Veer and Little Rabbit",
            "एक होता आपला छोटा वीर प्रथमेश गोगरकर आणि त्याचा मित्र मोती ससा. मम्मीने वीरला छान खाऊ दिला आणि वीर मोती ससासोबत हिरव्या बागेत खेळायला गेला. मोती टुणटुण उड्या मारत होता आणि वीर खदखदून हसत होता!",
            "Once upon a time, little Veer Prathamesh Gogarkar went to the green garden with his friend Moti Rabbit. Mummy gave Veer a yummy snack. Moti hopped around happily and Veer laughed with joy!",
            "#FCE7F3"
        ),
        StoryItem(
            "🚂",
            "बाबा आणि वीरची रेल्वे",
            "Dad and Veer's Magic Train",
            "एक दिवस पप्पांनी वीरसाठी एक जादूची छुक-छुक रेल्वे आणली. वीर त्या रेल्वेचा ड्रायव्हर झाला! पों पों भोंपू वाजवत रेल्वे भांडुपपासून श्रीवर्धनपर्यंत डोंगरातून, नदीवरून गेली. त्यात मम्मी, पप्पा, हर्षा आत्या, धानी आणि हत्ती दादा पण बसले होते!",
            "One day, Pappa brought a magic choo-choo train for Veer. Veer became the happy driver! Going beep beep, the train traveled from Bhandup to Shrivardhan with Mummy, Pappa, Harsha Attya, Dhani, and Baby Elephant!",
            "#DBEAFE"
        ),
        StoryItem(
            "🐘",
            "वीर आणि हत्ती दादा",
            "Veer and Baby Elephant",
            "सकाळी सकाळी वीरच्या अंगणात एक गोड हत्ती दादा आला. वीरने मम्मीला आणि धानीला बोलावून आणले! हत्ती दादाने सोंडेत थंडगार पाणी घेतले आणि फुलांवर फवारले. मग हत्ती दादाने वीरला पाठीवर बसवून बागेची सफर घडवली!",
            "One morning, a cute elephant came to Veer's garden. Veer called Mummy and Dhani to come and see! The elephant sprayed cool water on the flowers and gave Veer a fun ride!",
            "#D1FAE5"
        ),
        StoryItem(
            "🌙",
            "वीर, आई-बाबा आणि चांदोबा",
            "Veer, Mom-Dad & the Moon",
            "रात्र झाली, आकाशात चमकणारे तारे आले. मम्मी आणि पप्पांसोबत वीर खिडकीतून चांदोबा मामाकडे पाहत होता. चांदोबा मामा हळूच हसला आणि म्हणाला, शुभरात्री बाळ वीर, आता मस्त गोड झोप घे!",
            "It was night and bright stars twinkled in the sky. Veer looked at the smiling moon with Mummy and Pappa. The moon whispered softly, Good night sweet Veer, sleep tight!",
            "#E0E7FF"
        )
    )

    private val mrPoems = listOf(
        PoemItem(
            "🌙",
            "चांदोबा चांदोबा भागलास का?",
            "चांदोबा चांदोबा भागलास का?\nलिंबोणीच्या झाडामागे लपलास का?\nलिंबोणीचं झाड करवंदी\nमामाचा वाडा चिरेबंदी!\nमामानं दिली मला सुपाची बाहुली\nतुळशीखाली मी खेळायला बसली!",
            "चांदोबा चांदोबा भागलास का? लिंबोणीच्या झाडामागे लपलास का? लिंबोणीचं झाड करवंदी, मामाचा वाडा चिरेबंदी! मामानं दिली मला सुपाची बाहुली, तुळशीखाली मी खेळायला बसली!",
            "#E0E7FF"
        ),
        PoemItem(
            "🌧️",
            "ये रे ये रे पावसा",
            "ये रे ये रे पावसा,\nतुला देतो पैसा!\nपैसा झाला खोटा,\nपाऊस आला मोठा!\nये ग ये ग सरी,\nमाझे मडके भरी!\nसर आली धावून,\nमडके गेले वाहून!",
            "ये रे ये रे पावसा, तुला देतो पैसा! पैसा झाला खोटा, पाऊस आला मोठा! ये ग ये ग सरी, माझे मडके भरी! सर आली धावून, मडके गेले वाहून!",
            "#BAE6FD"
        ),
        PoemItem(
            "🐰",
            "ससा तो ससा",
            "ससा तो ससा कसा दिसतो?\nकापसासारखा मऊ मऊ असतो!\nडोळे त्याचे लाल लाल,\nकान त्याचे लांब लांब!\nगवत खातो कुरुम कुरुम,\nउड्या मारतो टुण टुण!",
            "ससा तो ससा कसा दिसतो? कापसासारखा मऊ मऊ असतो! डोळे त्याचे लाल लाल, कान त्याचे लांब लांब! गवत खातो कुरुम कुरुम, उड्या मारतो टुण टुण!",
            "#FCE7F3"
        ),
        PoemItem(
            "🐦",
            "चिमणी चिमणी इकडे ये",
            "चिमणी चिमणी इकडे ये,\nदाणे घे, पाणी पी!\nचिव चिव गाणे छान गा,\nभुर्रर्र उडून आकाशी जा!",
            "चिमणी चिमणी इकडे ये, दाणे घे, पाणी पी! चिव चिव गाणे छान गा, भुर्रर्र उडून आकाशी जा!",
            "#FEF08A"
        ),
        PoemItem(
            "🚂",
            "छुक छुक गाडी",
            "छुक छुक गाडी, आली रे आली,\nइंजिन गाडी चालली!\nधुर काढते फुस्स फुस्स,\nभोंपू वाजतो पों पों पों!\nसगळे बसूया वीरच्या गाडीत,\nमज्जा करूया खूप खूप!",
            "छुक छुक गाडी, आली रे आली, इंजिन गाडी चालली! धुर काढते फुस्स फुस्स, भोंपू वाजतो पों पों पों! सगळे बसूया वीरच्या गाडीत, मज्जा करूया खूप खूप!",
            "#A7F3D0"
        ),
        PoemItem(
            "🐱",
            "म्याऊँ म्याऊँ मांजर",
            "म्याऊँ म्याऊँ मांजरबाई,\nदूध प्यायला घरात येई!\nमऊ मऊ केस तिचे,\nलाडके पिल्लू गोड दिसे!\nमांजर म्हणते म्याऊँ म्याऊँ,\nउंदीरमामा पळा जाऊ!",
            "म्याऊँ म्याऊँ मांजरबाई, दूध प्यायला घरात येई! मऊ मऊ केस तिचे, लाडके पिल्लू गोड दिसे! मांजर म्हणते म्याऊँ म्याऊँ, उंदीरमामा पळा जाऊ!",
            "#FFEDD5"
        )
    )

    private val enPoems = listOf(
        PoemItem(
            "⭐",
            "Twinkle, Twinkle, Little Star",
            "Twinkle, twinkle, little star,\nHow I wonder what you are!\nUp above the world so high,\nLike a diamond in the sky!\nTwinkle, twinkle, little star,\nHow I wonder what you are!",
            "Twinkle, twinkle, little star! How I wonder what you are! Up above the world so high, like a diamond in the sky! Twinkle, twinkle, little star! How I wonder what you are!",
            "#FEF08A",
            "twinkle_twinkle"
        ),
        PoemItem(
            "🐑",
            "Baa, Baa, Black Sheep",
            "Baa, baa, black sheep,\nHave you any wool?\nYes sir, yes sir,\nThree bags full!\nOne for the master,\nAnd one for the dame,\nAnd one for little Veer,\nWho lives down the lane!",
            "Baa, baa, black sheep, have you any wool? Yes sir, yes sir, three bags full! One for the master, and one for the dame, and one for little Veer, who lives down the lane!",
            "#E0E7FF"
        ),
        PoemItem(
            "🥚",
            "Humpty Dumpty",
            "Humpty Dumpty sat on a wall,\nHumpty Dumpty had a great fall!\nAll the king's horses and all the king's men,\nCouldn't put Humpty together again!",
            "Humpty Dumpty sat on a wall, Humpty Dumpty had a great fall! All the king's horses and all the king's men, couldn't put Humpty together again!",
            "#FFEDD5"
        ),
        PoemItem(
            "🌧️",
            "Rain, Rain, Go Away",
            "Rain, rain, go away,\nCome again another day!\nLittle Veer wants to play,\nRain, rain, go away!",
            "Rain, rain, go away, come again another day! Little Veer wants to play, rain, rain, go away!",
            "#BAE6FD"
        ),
        PoemItem(
            "🚣",
            "Row, Row, Row Your Boat",
            "Row, row, row your boat,\nGently down the stream!\nMerrily, merrily, merrily, merrily,\nLife is but a dream!",
            "Row, row, row your boat, gently down the stream! Merrily, merrily, merrily, merrily, life is but a dream!",
            "#A7F3D0"
        ),
        PoemItem(
            "🚌",
            "The Wheels on the Bus",
            "The wheels on the bus go round and round,\nRound and round, round and round!\nThe wheels on the bus go round and round,\nAll through the town!\nThe horn on the bus goes beep, beep, beep,\nAll through the town!",
            "The wheels on the bus go round and round, round and round, round and round! The wheels on the bus go round and round, all through the town! The horn on the bus goes beep, beep, beep, all through the town!",
            "#FCE7F3"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (_: Exception) { }

        val rootOverlay = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#FFF9EC"), Color.parseColor("#FFF2D2"))
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Compact modern top bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.argb(235, 255, 249, 236))
            setPadding(12.dp(), 10.dp(), 12.dp(), 8.dp())
            elevation = 4f
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        titleCol.addView(TextView(this).apply {
            text = "🌟 वीरची शाळा"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E3A8A"))
        })

        titleCol.addView(TextView(this).apply {
            text = "वीर • मम्मी ❤️ पप्पा"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#DB2777"))
        })
        topBar.addView(titleCol)

        langToggleBtn = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                38.dp()
            ).apply { setMargins(0, 0, 6.dp(), 0) }
            setOnClickListener {
                animatePop(this)
                setLanguageMode(!isEnglish)
            }
        }
        topBar.addView(langToggleBtn)

        starBadgeBtn = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#B45309"))
            setPadding(10.dp(), 6.dp(), 10.dp(), 6.dp())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 40f
                setStroke(4, Color.parseColor("#FDE68A"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                38.dp()
            )
            setOnClickListener {
                animatePop(this)
                showStarJarDialog()
            }
        }
        topBar.addView(starBadgeBtn)
        root.addView(topBar)

        // Scrollable main content
        contentFrame = FrameLayout(this).apply {
            setPadding(6.dp(), 6.dp(), 6.dp(), 4.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        root.addView(contentFrame)

        // Thumb-friendly modern Bottom Navigation Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FFFDF7"))
            setPadding(4.dp(), 6.dp(), 4.dp(), 8.dp())
            elevation = 14f
        }

        tabButtons.clear()
        tabIconPills.clear()
        tabLabelsText.clear()

        for (index in 0..4) {
            val itemCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(2.dp(), 2.dp(), 2.dp(), 2.dp())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    animatePop(this)
                    switchTab(index)
                }
            }
            val iconPill = TextView(this).apply {
                text = tabEmojis[index]
                textSize = 18f
                gravity = Gravity.CENTER
                setPadding(12.dp(), 4.dp(), 12.dp(), 4.dp())
                layoutParams = LinearLayout.LayoutParams(
                    48.dp(),
                    32.dp()
                )
            }
            val lbl = TextView(this).apply {
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 2.dp(), 0, 0)
            }
            itemCol.addView(iconPill)
            itemCol.addView(lbl)
            tabButtons.add(itemCol)
            tabIconPills.add(iconPill)
            tabLabelsText.add(lbl)
            bottomBar.addView(itemCol)
        }
        root.addView(bottomBar)

        rootOverlay.addView(root)

        // Floating confetti celebration layer (non-interactive)
        confettiView = ConfettiView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            elevation = 30f
        }
        rootOverlay.addView(confettiView)

        updateLangButtons()
        updateStarBadge()
        setContentView(rootOverlay)
        initTts()
        switchTab(0)
        addChildLockButton()
    }

    private fun animatePop(view: View) {
        try {
            view.animate().cancel()
            view.scaleX = 0.90f
            view.scaleY = 0.90f
            view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260L)
                .setInterpolator(OvershootInterpolator(2.2f))
                .start()
        } catch (_: Exception) { }
    }

    private fun getStarCount(): Int =
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_STARS, 0)

    private fun saveStarCount(count: Int) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_STARS, if (count < 0) 0 else count)
            .apply()
    }

    private fun updateStarBadge() {
        starBadgeBtn.text = "⭐ ${getStarCount()}"
    }

    private fun awardStar(message: String? = null) {
        val next = getStarCount() + 1
        saveStarCount(next)
        updateStarBadge()
        animatePop(starBadgeBtn)
        try { confettiView.burst() } catch (_: Exception) { }
        try { toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 200) } catch (_: Exception) { }
        val toastText = message ?: if (isEnglish) "⭐ +1 Star for Veer!" else "⭐ शाब्बास! वीरला १ तारा!"
        lastAwardedMsg = toastText
        Toast.makeText(this, toastText, Toast.LENGTH_SHORT).show()
    }

    private fun showStarJarDialog() {
        val stars = getStarCount()
        speak(if (isEnglish) "Veer has $stars stars!" else "वीरकडे $stars तारे आहेत! शाब्बास!")

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18.dp(), 14.dp(), 18.dp(), 12.dp())
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#FFFDF5"), Color.parseColor("#FEF3C7"))
            )
        }

        box.addView(TextView(this).apply {
            text = "🫙✨ $stars ${if (isEnglish) "Stars" else "तारे"}"
            textSize = 26f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#B45309"))
            setPadding(0, 0, 0, 6.dp())
        })

        val nextSticker = stickerRewards.firstOrNull { stars < it.starsRequired }
        box.addView(TextView(this).apply {
            text = if (nextSticker != null) {
                val left = nextSticker.starsRequired - stars
                if (isEnglish) "$left more for ${nextSticker.emoji} ${nextSticker.enTitle}!"
                else "${nextSticker.emoji} ${nextSticker.mrTitle} साठी अजून $left तारे!"
            } else {
                if (isEnglish) "🎉 All stickers unlocked! Superstar Veer!"
                else "🎉 सगळे स्टिकर्स मिळाले! सुपरस्टार वीर!"
            }
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#78350F"))
            setPadding(0, 0, 0, 12.dp())
        })

        var idx = 0
        while (idx < stickerRewards.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 8.dp()) }
            }
            for (c in 0..2) {
                if (idx + c < stickerRewards.size) {
                    val s = stickerRewards[idx + c]
                    val unlocked = stars >= s.starsRequired
                    val tile = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(6.dp(), 10.dp(), 6.dp(), 10.dp())
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor(if (unlocked) s.bgHex else "#E2E8F0"))
                            cornerRadius = 24f
                            setStroke(3, Color.WHITE)
                        }
                        alpha = if (unlocked) 1f else 0.65f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(4.dp(), 0, 4.dp(), 0)
                        }
                    }
                    tile.addView(TextView(this).apply {
                        text = if (unlocked) s.emoji else "🔒"
                        textSize = 26f
                        gravity = Gravity.CENTER
                    })
                    tile.addView(TextView(this).apply {
                        text = if (isEnglish) s.enTitle else s.mrTitle
                        textSize = 11f
                        gravity = Gravity.CENTER
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor("#1E293B"))
                    })
                    tile.addView(TextView(this).apply {
                        text = "⭐ ${s.starsRequired}"
                        textSize = 11f
                        gravity = Gravity.CENTER
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor("#92400E"))
                    })
                    row.addView(tile)
                }
            }
            box.addView(row)
            idx += 3
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "⭐ Veer's Star Jar" else "⭐ वीरची स्टार जार")
            .setView(box)
            .setPositiveButton(if (isEnglish) "Play More!" else "अजून खेळूया!", null)
            .setNeutralButton(if (isEnglish) "Reset" else "रीसेट") { _, _ ->
                saveStarCount(0)
                updateStarBadge()
                Toast.makeText(this, if (isEnglish) "Reset done!" else "स्टार जार रीसेट झाले!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun updateTabBarHighlights() {
        for (i in tabIconPills.indices) {
            val active = (i == currentTab)
            val accent = Color.parseColor(tabColors[i])
            tabIconPills[i].background = GradientDrawable().apply {
                setColor(if (active) accent else Color.TRANSPARENT)
                cornerRadius = 40f
            }
            tabLabelsText[i].setTextColor(if (active) accent else Color.parseColor("#64748B"))
        }
    }

    private fun updateLangButtons() {
        langToggleBtn.apply {
            text = if (isEnglish) "🇬🇧 EN" else "🇮🇳 म"
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                if (isEnglish) intArrayOf(Color.parseColor("#2563EB"), Color.parseColor("#0284C7"))
                else intArrayOf(Color.parseColor("#EA580C"), Color.parseColor("#F59E0B"))
            ).apply {
                cornerRadius = 40f
            }
        }
        val labels = if (isEnglish) {
            listOf("Veer", "Family", "Learn", "Play", "Story")
        } else {
            listOf("मी वीर", "कुटुंब", "शिका", "खेळ", "गोष्ट")
        }
        for (i in tabLabelsText.indices) {
            tabLabelsText[i].text = labels[i]
        }
        updateTabBarHighlights()
    }

    private fun setLanguageMode(english: Boolean) {
        isEnglish = english
        updateLangButtons()
        applyTtsLanguage()
        switchTab(currentTab)
        if (isEnglish) {
            speak("Hello Veer! Let's learn in English!")
        } else {
            speak("नमस्कार वीर! आता आपण मराठीत शिकूया!")
        }
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(this, { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    applyTtsLanguage()
                } else {
                    tts = TextToSpeech(this) { fallbackStatus ->
                        if (fallbackStatus == TextToSpeech.SUCCESS) {
                            isTtsReady = true
                            applyTtsLanguage()
                        }
                    }
                }
            }, "com.google.android.tts")
        } catch (_: Exception) { }
    }

    private fun applyTtsLanguage() {
        if (!isTtsReady) return
        try {
            if (isEnglish) {
                val res = tts?.setLanguage(Locale("en", "IN"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
            } else {
                var res = tts?.setLanguage(Locale("mr", "IN"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    res = tts?.setLanguage(Locale("hi", "IN"))
                }
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
            }
            try {
                val targetLang = if (isEnglish) "en" else "mr"
                val fallbackLang = if (isEnglish) "en" else "hi"
                val allVoices = tts?.voices?.filter { !it.isNetworkConnectionRequired } ?: emptyList()
                val preferred = allVoices
                    .filter { it.locale.language == targetLang || it.locale.language == fallbackLang }
                    .maxByOrNull { v ->
                        var s = 0
                        if (v.locale.language == targetLang) s += 50
                        if (v.locale.country == "IN") s += 30
                        s += v.quality
                        val n = v.name.lowercase()
                        if (n.contains("google") || n.contains("wavenet") || n.contains("neural")) s += 40
                        if (n.contains("female") || n.contains("f00") || n.contains("iob") || n.contains("sfg")) s += 15
                        s
                    }
                if (preferred != null) tts?.voice = preferred
            } catch (_: Exception) { }
            tts?.setSpeechRate(0.90f)
            tts?.setPitch(1.08f)
        } catch (_: Exception) { }
    }

    private fun speakEnglish(text: String) {
        if (!isTtsReady) return
        stopAllAudio()
        tts?.language = java.util.Locale("en", "IN")
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "month")
    }

    private fun speak(text: String) {
        if (!isTtsReady) return
        try {
            applyTtsLanguage()
            tts?.setSpeechRate(0.90f)
            tts?.setPitch(1.08f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "veer_${System.currentTimeMillis()}")
        } catch (_: Exception) { }
    }

    private fun recitePoem(poemLines: String) {
        if (!isTtsReady) return
        try {
            tts?.stop()
            tts?.setSpeechRate(if (isEnglish) 0.78f else 0.80f)
            tts?.setPitch(1.16f)
            val lines = poemLines.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            lines.forEachIndexed { idx, line ->
                val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                tts?.speak(line, mode, null, "poem_${idx}_${System.currentTimeMillis()}")
                if (idx < lines.lastIndex) {
                    tts?.playSilentUtterance(420L, TextToSpeech.QUEUE_ADD, "pause_${idx}_${System.currentTimeMillis()}")
                }
            }
        } catch (_: Exception) { }
    }

    private fun voiceFile(key: String): File = File(filesDir, "voice_$key.m4a")

    private fun getAudioKind(key: String): String =
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("audio_kind_$key", "") ?: ""

    private fun setAudioKind(key: String, kind: String?) {
        val editor = getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (kind == null) editor.remove("audio_kind_$key") else editor.putString("audio_kind_$key", kind)
        editor.apply()
    }

    private fun launchAudioPicker(key: String) {
        stopAllAudio()
        pendingAudioKey = key
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PICK_AUDIO)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                if (isEnglish) "Could not open audio picker." else "ऑडिओ फाईल उघडता आली नाही.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun saveAudioFromUri(key: String, uri: Uri): Boolean {
        return try {
            val outFile = voiceFile(key)
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return false
            if (outFile.length() < 200L) {
                outFile.delete()
                return false
            }
            setAudioKind(key, "mp3")
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun stopPlayback() {
        try { tts?.stop() } catch (_: Exception) { }
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) { }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) { }
        mediaPlayer = null
    }

    private fun stopAllAudio() {
        stopPlayback()
        if (mediaRecorder != null) {
            try { mediaRecorder?.stop() } catch (_: Exception) { }
            try { mediaRecorder?.release() } catch (_: Exception) { }
            mediaRecorder = null
            recordingVoiceKey = null
        }
        activeWaveView?.stopAnimating()
        activeWaveView = null
    }

    private fun playSavedVoice(key: String): Boolean {
        val file = voiceFile(key)
        if (!file.exists() || file.length() < 200L) return false
        return try {
            stopAllAudio()
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                try { mp.release() } catch (_: Exception) { }
                if (mediaPlayer === mp) mediaPlayer = null
                activeWaveView?.stopAnimating()
                activeWaveView = null
                awardStar(if (isEnglish) "Yay! Finished! +1 Star!" else "वाह! पूर्ण ऐकले! +१ तारा!")
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun getDrawableResId(resName: String): Int {
        return try {
            resources.getIdentifier(resName, "drawable", packageName)
        } catch (_: Exception) {
            0
        }
    }

    private fun getRawResId(rawResName: String?): Int {
        if (rawResName.isNullOrBlank()) return 0
        return try {
            resources.getIdentifier(rawResName, "raw", packageName)
        } catch (_: Exception) {
            0
        }
    }

    private fun playBundledRawAudio(rawResName: String?): Boolean {
        val resId = getRawResId(rawResName)
        if (resId == 0) return false
        return try {
            stopAllAudio()
            val mp = MediaPlayer.create(this, resId) ?: return false
            mp.setOnCompletionListener {
                try { mp.release() } catch (_: Exception) { }
                if (mediaPlayer === mp) mediaPlayer = null
                activeWaveView?.stopAnimating()
                activeWaveView = null
                awardStar(if (isEnglish) "Yay! Song finished! +1 Star!" else "वाह! गाणे पूर्ण ऐकले! +१ तारा!")
            }
            mp.start()
            mediaPlayer = mp
            true
        } catch (_: Exception) {
            false
        }
    }

    // res/raw मध्ये snd_*.mp3 असेल तर खरा आवाज, नाहीतर TTS
    private fun playAnimalSound(emoji: String): Boolean {
        val name = when (emoji) {
            "🦁" -> "snd_lion"
            "🐘" -> "snd_elephant"
            "🐶" -> "snd_dog"
            "🐱" -> "snd_cat"
            "🐄" -> "snd_cow"
            "🦜" -> "snd_parrot"
            "🦚" -> "snd_peacock"
            "🐓" -> "snd_rooster"
            "🐦" -> "snd_sparrow"
            "🦆" -> "snd_duck"
            "🦉" -> "snd_owl"
            else -> return false
        }
        val resId = getRawResId(name)
        if (resId == 0) return false
        stopAllAudio()
        tts?.stop()
        val mp = MediaPlayer.create(this, resId) ?: return false
        mp.setOnCompletionListener {
            it.release()
            if (mediaPlayer === it) mediaPlayer = null
        }
        mp.start()
        mediaPlayer = mp
        return true
    }

    private fun toggleVoiceRecording(key: String) {
        if (recordingVoiceKey == key && mediaRecorder != null) {
            val savedFile = voiceFile(key)
            try {
                mediaRecorder?.stop()
            } catch (_: Exception) {
                savedFile.delete()
            }
            try {
                mediaRecorder?.release()
            } catch (_: Exception) { }
            mediaRecorder = null
            recordingVoiceKey = null
            if (savedFile.exists() && savedFile.length() > 200L) {
                setAudioKind(key, "mom")
                Toast.makeText(
                    this,
                    if (isEnglish) "❤️ Mom's voice saved!" else "❤️ आईचा आवाज सेव्ह झाला!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            switchTab(if (key == "whose_veer") 2 else 4)
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingRecordKey = key
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_RECORD_AUDIO)
            return
        }

        startRecording(key)
    }

    private fun startRecording(key: String) {
        stopAllAudio()
        val outFile = voiceFile(key)
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(44100)
            recorder.setAudioEncodingBitRate(96000)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            recordingVoiceKey = key
            Toast.makeText(
                this,
                if (isEnglish) "🎤 Recording Mom's voice..." else "🎤 आईचा आवाज रेकॉर्ड होत आहे...",
                Toast.LENGTH_SHORT
            ).show()
            switchTab(4)
        } catch (_: Exception) {
            try { mediaRecorder?.release() } catch (_: Exception) { }
            mediaRecorder = null
            recordingVoiceKey = null
            Toast.makeText(
                this,
                if (isEnglish) "Please add RECORD_AUDIO permission in AndroidManifest.xml" else "रेकॉर्डिंग सुरू करता आलं नाही (मायक्रोफोन परवानगी तपासा)",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_RECORD_AUDIO) {
            val key = pendingRecordKey
            pendingRecordKey = null
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED && key != null) {
                startRecording(key)
            } else {
                Toast.makeText(
                    this,
                    if (isEnglish) "Microphone permission needed" else "आवाज रेकॉर्ड करण्यासाठी मायक्रोफोनची परवानगी द्या",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun addVoiceControlRow(parent: LinearLayout, voiceKey: String) {
        val isRec = (recordingVoiceKey == voiceKey)
        val hasSaved = voiceFile(voiceKey).exists()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10.dp(), 0, 0)
        }

        val mp3Btn = TextView(this).apply {
            text = if (hasSaved) {
                if (isEnglish) "🎵 Change MP3" else "🎵 MP3 बदला"
            } else {
                if (isEnglish) "🎵 Select MP3" else "🎵 MP3 निवडा"
            }
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8.dp(), 7.dp(), 8.dp(), 7.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0284C7"))
                cornerRadius = 20f
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 6.dp(), 0)
            }
            setOnClickListener { launchAudioPicker(voiceKey) }
        }
        row.addView(mp3Btn)

        val recBtn = TextView(this).apply {
            text = when {
                isRec -> if (isEnglish) "⏹️ Stop & Save" else "⏹️ थांबवा / सेव्ह"
                else -> if (isEnglish) "🎤 Record" else "🎤 आवाज रेकॉर्ड"
            }
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8.dp(), 7.dp(), 8.dp(), 7.dp())
            background = GradientDrawable().apply {
                setColor(
                    Color.parseColor(
                        when {
                            isRec -> "#DC2626"
                            hasSaved -> "#0F766E"
                            else -> "#7C3AED"
                        }
                    )
                )
                cornerRadius = 20f
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { toggleVoiceRecording(voiceKey) }
        }
        row.addView(recBtn)

        if (hasSaved && !isRec) {
            val delBtn = TextView(this).apply {
                text = "🗑️"
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(10.dp(), 6.dp(), 10.dp(), 6.dp())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 20f
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6.dp(), 0, 0, 0) }
                setOnClickListener {
                    stopPlayback()
                    voiceFile(voiceKey).delete()
                    setAudioKind(voiceKey, null)
                    Toast.makeText(
                        this@MainActivity,
                        if (isEnglish) "Audio removed" else "ऑडिओ काढून टाकला",
                        Toast.LENGTH_SHORT
                    ).show()
                    switchTab(4)
                }
            }
            row.addView(delBtn)
        }

        parent.addView(row)
    }

    private fun switchTab(index: Int) {
        currentTab = index
        updateTabBarHighlights()
        stopAllAudio()
        contentFrame.removeAllViews()
        when (index) {
            0 -> contentFrame.addView(buildAboutVeerView())
            1 -> contentFrame.addView(buildFamilyView())
            2 -> contentFrame.addView(buildLearnView())
            3 -> contentFrame.addView(buildPlayView())
            4 -> contentFrame.addView(buildStoryView())
        }
    }

    // ==================== TAB 0: ABOUT VEER (FIRST TAB) ====================

    private fun getAboutVeerCards(): List<LearnCard> {
        val customAddr = getSavedAddress()
        val mrHome = if (customAddr.isNotEmpty()) {
            "माझ्या घराचा पत्ता आहे, $customAddr"
        } else {
            "माझं घर भांडुप पश्चिम, मुंबई इथे आहे!"
        }
        val enHome = if (customAddr.isNotEmpty()) {
            "My home address is, $customAddr"
        } else {
            "My home is in Bhandup West, Mumbai!"
        }
        val homeLabel = if (customAddr.isNotEmpty()) customAddr else "भांडुप पश्चिम\nBhandup West"

        return listOf(
            LearnCard(
                "👦",
                "वीर प्रथमेश गोगरकर",
                "माझं पूर्ण नाव वीर प्रथमेश गोगरकर आहे!",
                "My full name is Veer Prathamesh Gogarkar!",
                "#DBEAFE",
                "photo_veer"
            ),
            LearnCard(
                "🎂",
                "१३ डिसेंबर २०२३\n13 Dec 2023",
                "माझा वाढदिवस १३ डिसेंबर २०२३ ला झाला! हॅपी बर्थडे वीर!",
                "My birthday is on 13th December 2023! Happy birthday Veer!",
                "#FCE7F3"
            ),
            LearnCard(
                "❤️",
                "मम्मी\nपप्पा",
                "माझ्या आईचं नाव सीमा आणि बाबांचं नाव प्रथमेश आहे!",
                "My mommy's name is Seema and daddy's name is Prathamesh!",
                "#FECACA",
                "photo_seema"
            ),
            LearnCard(
                "🏢",
                homeLabel,
                mrHome,
                enHome,
                "#FEF08A"
            ),
            LearnCard(
                "🌴",
                "भट्टीचा माळ,\nश्रीवर्धन, रायगड",
                "माझं गाव भट्टीचा माळ, श्रीवर्धन, रायगड आहे! तिथे खूप मज्जा येते!",
                "My native village is Bhatti Cha Mal, Shrivardhan, Raigad!",
                "#A7F3D0"
            ),
            LearnCard(
                "🎉",
                "Happy Birthday\nVeer!",
                "हॅपी बर्थडे टू यू! हॅपी बर्थडे डिअर वीर!",
                "Happy birthday to you! Happy birthday dear Veer!",
                "#DDD6FE"
            )
        )
    }

    private fun buildAboutVeerView(): View {
        val cards = getAboutVeerCards()
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2.dp(), 2.dp(), 2.dp(), 12.dp())
        }

        val bannerResId = getDrawableResId("veer_aai_baba")
        if (bannerResId != 0) {
            val bannerCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FFFDF7"))
                    cornerRadius = 32f
                    setStroke(6, Color.WHITE)
                }
                clipToOutline = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(5.dp(), 2.dp(), 5.dp(), 8.dp()) }
                setOnClickListener {
                    speak(
                        if (isEnglish) {
                            "Hello! I am Veer Prathamesh Gogarkar with my loving Mummy and Pappa!"
                        } else {
                            "नमस्कार! मी वीर प्रथमेश गोगरकर! ही माझी लाडकी मम्मी आणि पप्पा!"
                        }
                    )
                }
            }
            bannerCard.addView(ImageView(this).apply {
                setImageResource(bannerResId)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    200.dp()
                )
            })
            bannerCard.addView(TextView(this).apply {
                text = if (isEnglish) "Veer, Mummy ❤️ Pappa" else "वीर, मम्मी ❤️ पप्पा"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1E3A8A"))
                gravity = Gravity.CENTER
                setPadding(8.dp(), 6.dp(), 8.dp(), 7.dp())
            })
            list.addView(bannerCard)
        }

        renderCardRows(list, cards)

        val addVeerPhotoBtn = TextView(this).apply {
            text = if (isEnglish) "📸 Add Veer's Photo (Or Long Press Card)" else "📸 वीरचा फोटो जोडा (गॅलरीतून)"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(12.dp(), 11.dp(), 12.dp(), 11.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#7C3AED"))
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6.dp(), 10.dp(), 6.dp(), 4.dp()) }
            setOnClickListener { launchPhotoPicker("photo_veer") }
        }
        list.addView(addVeerPhotoBtn)

        val editAddrBtn = TextView(this).apply {
            text = if (isEnglish) "✏️ Save Full Home Address (Private on Phone)" else "✏️ घरचा पूर्ण पत्ता सेव्ह करा (फक्त फोनवर)"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(12.dp(), 11.dp(), 12.dp(), 11.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F766E"))
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6.dp(), 6.dp(), 6.dp(), 8.dp()) }
            setOnClickListener { showAddressDialog() }
        }
        list.addView(editAddrBtn)

        scroll.addView(list)
        return scroll
    }

    // ==================== TAB 1: DYNAMIC FAMILY MANAGER ====================

    private fun getFamilyList(): MutableList<FamilyMember> {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_FAMILY)) {
            val defaults = mutableListOf(
                FamilyMember("m_seema", "आई / Mommy", "सीमा (Seema)", "👩", "photo_seema"),
                FamilyMember("m_prathamesh", "बाबा / Daddy", "प्रथमेश (Prathamesh)", "👨", "photo_prathamesh"),
                FamilyMember("m_harsha", "आत्या / Aunt", "हर्षा (Harsha)", "👩‍🦰", "photo_harsha"),
                FamilyMember("m_dhani", "बहीण / Sister", "धानी (Dhani)", "👧", "photo_dhani"),
                FamilyMember("m_sweety", "मावशी / Aunt", "स्वीटी (Sweety)", "👩", "photo_sweety"),
                FamilyMember("m_aaji", "आजी / Grandma", "आजी (Aaji)", "👵", "photo_aaji"),
                FamilyMember("m_ajoba", "आजोबा / Grandpa", "आजोबा (Ajoba)", "👴", "photo_ajoba"),
                FamilyMember("m_jui", "आत्या / Aunt", "जुई (Jui)", "👩", "photo_jui")
            )
            saveFamilyList(defaults)
            prefs.edit().putBoolean("migrated_sweety_v1", true).putBoolean("migrated_elders_v1", true).apply()
            return defaults
        }

        val raw = prefs.getString(KEY_FAMILY, "[]") ?: "[]"
        val list = mutableListOf<FamilyMember>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    FamilyMember(
                        obj.optString("id", "fam_$i"),
                        obj.optString("relation", ""),
                        obj.optString("name", ""),
                        obj.optString("emoji", "😊"),
                        obj.optString("photoKey", "fam_$i")
                    )
                )
            }
        } catch (_: Exception) { }
        if (!prefs.getBoolean("migrated_sweety_v1", false)) {
            if (list.none { it.id == "m_sweety" || it.photoKey == "photo_sweety" }) {
                list.add(FamilyMember("m_sweety", "मावशी / Aunt", "स्वीटी (Sweety)", "👩", "photo_sweety"))
                saveFamilyList(list)
            }
            prefs.edit().putBoolean("migrated_sweety_v1", true).apply()
        }
        // आधीच install असलेल्या अ‍ॅपमध्ये आजी, आजोबा, जुई आत्या जोडतो
        if (!prefs.getBoolean("migrated_elders_v1", false)) {
            listOf(
                FamilyMember("m_aaji", "आजी / Grandma", "आजी (Aaji)", "👵", "photo_aaji"),
                FamilyMember("m_ajoba", "आजोबा / Grandpa", "आजोबा (Ajoba)", "👴", "photo_ajoba"),
                FamilyMember("m_jui", "आत्या / Aunt", "जुई (Jui)", "👩", "photo_jui")
            ).forEach { m -> if (list.none { it.id == m.id }) list.add(m) }
            saveFamilyList(list)
            prefs.edit().putBoolean("migrated_elders_v1", true).apply()
        }
        return list
    }

    // बोलताना वापरायची नावं
    private fun spokenName(m: FamilyMember): String {
        fun isPerson(key: String, mr: String, en: String) =
            m.photoKey == key || m.name.contains(mr) || m.name.contains(en, ignoreCase = true)
        return when {
            isPerson("photo_sweety", "स्वीटी", "sweety") -> if (isEnglish) "Sweety Mavshi" else "स्वीटी मावशी"
            isPerson("photo_harsha", "हर्षा", "harsha") -> if (isEnglish) "Harsha Attya" else "हर्षा आत्या"
            isPerson("photo_jui", "जुई", "jui") -> if (isEnglish) "Jui Attya" else "जुई आत्या"
            m.id == "m_seema" -> if (isEnglish) "Mummy" else "मम्मी"
            m.id == "m_prathamesh" -> if (isEnglish) "Pappa" else "पप्पा"
            else -> m.name.substringBefore(" (")
        }
    }

    // 🔒 वीर चुकून अ‍ॅपबाहेर जाऊ नये (Android screen pinning)
    private fun isLocked(): Boolean =
        (getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager).lockTaskModeState !=
            android.app.ActivityManager.LOCK_TASK_MODE_NONE

    private fun addChildLockButton() {
        val button = TextView(this).apply {
            text = "🔓"
            textSize = 16f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 40f; setStroke(3, Color.parseColor("#DDD6FE")) }
        }
        button.setOnClickListener {
            if (isLocked()) askParentToUnlock()
            else try { startLockTask() } catch (_: Exception) { }
        }
        // पिन सुरू/बंद झाल्यावर चिन्ह बदलतं
        val refresh = object : Runnable {
            override fun run() {
                button.text = if (isLocked()) "🔒" else "🔓"
                button.postDelayed(this, 1000L)
            }
        }
        button.post(refresh)
        // स्कोअरच्या शेजारी, वरच्या पट्टीतच
        val bar = starBadgeBtn.parent as LinearLayout
        bar.addView(button, LinearLayout.LayoutParams(36.dp(), 36.dp()).apply { setMargins(6.dp(), 0, 0, 0) })
    }

    private fun askParentToUnlock() {
        val a = (6..9).random()
        val b = (6..9).random()
        val input = android.widget.EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        android.app.AlertDialog.Builder(this)
            .setTitle("फक्त मोठ्यांसाठी: $a × $b = ?")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                if (input.text.toString().toIntOrNull() == a * b) try { stopLockTask() } catch (_: Exception) { }
            }
            .setNegativeButton("रद्द", null)
            .show()
    }

    private fun whereGone(m: FamilyMember): String {
        val male = listOf("पप्पा", "आजोबा", "काका", "मामा").any { it in spokenName(m) } ||
            listOf("Grandpa", "Uncle").any { it in m.relation }
        return when {
            male -> "कुठे गेले"
            "Brother" in m.relation || "भाऊ" in m.relation -> "कुठे गेला"
            else -> "कुठे गेली"
        }
    }

    private fun saveFamilyList(list: List<FamilyMember>) {
        val arr = JSONArray()
        for (m in list) {
            val obj = JSONObject().apply {
                put("id", m.id)
                put("relation", m.relation)
                put("name", m.name)
                put("emoji", m.emoji)
                put("photoKey", m.photoKey)
            }
            arr.put(obj)
        }
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_FAMILY, arr.toString())
            .apply()
    }

    private fun buildFamilyView(): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val addBtn = TextView(this).apply {
            text = if (isEnglish) "➕ Add Family Member" else "➕ नवीन कुटुंब सदस्य जोडा"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(12.dp(), 11.dp(), 12.dp(), 11.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#7C3AED"))
                cornerRadius = 26f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6.dp(), 2.dp(), 6.dp(), 8.dp()) }
            setOnClickListener { showFamilyMemberDialog(null) }
        }
        wrapper.addView(addBtn)

        val members = getFamilyList()

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2.dp(), 2.dp(), 2.dp(), 12.dp())
        }

        if (members.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = if (isEnglish) "Tap '+ Add Family Member' above to add someone!" else "वरच्या '➕ नवीन सदस्य जोडा' बटनावरून नाव जोडा!"
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#475569"))
                setPadding(16.dp(), 32.dp(), 16.dp(), 32.dp())
            }
            listLayout.addView(emptyText)
        } else {
            var i = 0
            while (i < members.size) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 3.dp(), 0, 3.dp())
                }
                for (col in 0..1) {
                    val idx = i + col
                    if (idx < members.size) {
                        val member = members[idx]
                        val bgHex = cardColors[idx % cardColors.size]
                        val box = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            setPadding(8.dp(), 14.dp(), 8.dp(), 14.dp())
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor(bgHex))
                                cornerRadius = 32f
                                setStroke(4, Color.WHITE)
                            }
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                setMargins(5.dp(), 3.dp(), 5.dp(), 3.dp())
                            }
                            setOnClickListener {
                                val speech = if (isEnglish) {
                                    "This is ${spokenName(member)}!"
                                } else {
                                    "ही आहे वीरची लाडकी ${spokenName(member)}!".takeIf { spokenName(member).let { n -> listOf("मम्मी", "आत्या", "मावशी").any { it in n } } } ?: "हे आहेत वीरचे लाडके ${spokenName(member)}!"
                                }
                                speak(speech)
                            }
                            setOnLongClickListener {
                                showFamilyActionMenu(idx)
                                true
                            }
                        }

                        addAvatarOrEmoji(box, member.photoKey, member.emoji)

                        val relView = TextView(this).apply {
                            text = member.relation
                            textSize = 13f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.parseColor("#6D28D9"))
                            gravity = Gravity.CENTER
                            setPadding(0, 6.dp(), 0, 0)
                        }

                        val nameView = TextView(this).apply {
                            text = member.name
                            textSize = 16f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.parseColor("#1F2937"))
                            gravity = Gravity.CENTER
                            setPadding(0, 2.dp(), 0, 0)
                        }

                        box.addView(relView)
                        box.addView(nameView)
                        row.addView(box)
                    }
                }
                listLayout.addView(row)
                i += 2
            }
        }

        val hintText = TextView(this).apply {
            text = if (isEnglish) {
                "💡 Tip: Long press any card to Add Photo, Edit, or Delete"
            } else {
                "💡 टीप: फोटो लावण्यासाठी किंवा माहिती बदलण्यासाठी कार्डवर बोट दाबून धरा"
            }
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#475569"))
            setPadding(8.dp(), 10.dp(), 8.dp(), 8.dp())
        }
        listLayout.addView(hintText)

        scroll.addView(listLayout)
        wrapper.addView(scroll)
        return wrapper
    }

    private fun showFamilyActionMenu(index: Int) {
        val members = getFamilyList()
        if (index !in members.indices) return
        val member = members[index]

        val options = if (isEnglish) {
            arrayOf("📸 Add / Change Photo", "✏️ Edit Name & Relation", "🗑️ Remove Member")
        } else {
            arrayOf("📸 फोटो जोडा / बदला", "✏️ नाव व नाते बदला", "🗑️ सदस्य काढून टाका")
        }

        AlertDialog.Builder(this)
            .setTitle("${member.emoji} ${member.name} (${member.relation})")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchPhotoPicker(member.photoKey)
                    1 -> showFamilyMemberDialog(index)
                    2 -> {
                        val updated = getFamilyList()
                        if (index in updated.indices) {
                            val removed = updated.removeAt(index)
                            saveFamilyList(updated)
                            File(filesDir, "${removed.photoKey}.jpg").delete()
                            Toast.makeText(
                                this,
                                if (isEnglish) "Removed" else "काढून टाकले",
                                Toast.LENGTH_SHORT
                            ).show()
                            switchTab(1)
                        }
                    }
                }
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "रद्द", null)
            .show()
    }

    private fun showFamilyMemberDialog(editIndex: Int?) {
        val members = getFamilyList()
        val existing = if (editIndex != null && editIndex in members.indices) members[editIndex] else null

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(42, 24, 42, 12)
        }

        val relLabel = TextView(this).apply {
            text = if (isEnglish) "Relation (e.g. Grandma, Mama, Uncle):" else "नाते (उदा. आजी, आजोबा, मामा, काका, ताई):"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        val relInput = EditText(this).apply {
            hint = "उदा. आजी / Grandma"
            setText(existing?.relation ?: "")
        }

        val nameLabel = TextView(this).apply {
            text = if (isEnglish) "\nName:" else "\nनाव:"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        val nameInput = EditText(this).apply {
            hint = "उदा. सुनिता / Sunita"
            setText(existing?.name ?: "")
        }

        val emojiLabel = TextView(this).apply {
            text = if (isEnglish) "\nSelect Icon:" else "\nआयकॉन निवडा:"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 8)
        }

        val emojiChoices = listOf("👩", "👨", "👵", "👴", "👩‍🦰", "🧔", "👧", "👦", "👶", "❤️")
        var selectedEmoji = existing?.emoji ?: "👩"
        val emojiViews = mutableListOf<TextView>()

        val emojiScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val emojiRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        fun refreshEmojiHighlight() {
            for (i in emojiChoices.indices) {
                val isSel = (emojiChoices[i] == selectedEmoji)
                emojiViews[i].background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (isSel) "#DDD6FE" else "#F1F5F9"))
                    cornerRadius = 20f
                    if (isSel) setStroke(4, Color.parseColor("#7C3AED"))
                }
            }
        }

        for (em in emojiChoices) {
            val tv = TextView(this).apply {
                text = em
                textSize = 24f
                setPadding(16, 10, 16, 10)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 8, 0) }
                setOnClickListener {
                    selectedEmoji = em
                    refreshEmojiHighlight()
                }
            }
            emojiViews.add(tv)
            emojiRow.addView(tv)
        }
        refreshEmojiHighlight()
        emojiScroll.addView(emojiRow)

        layout.addView(relLabel)
        layout.addView(relInput)
        layout.addView(nameLabel)
        layout.addView(nameInput)
        layout.addView(emojiLabel)
        layout.addView(emojiScroll)

        AlertDialog.Builder(this)
            .setTitle(
                if (existing != null) {
                    if (isEnglish) "✏️ Edit Family Member" else "✏️ सदस्य माहिती बदला"
                } else {
                    if (isEnglish) "➕ Add Family Member" else "➕ नवीन कुटुंब सदस्य जोडा"
                }
            )
            .setView(layout)
            .setPositiveButton(if (isEnglish) "Save" else "सेव्ह करा") { _, _ ->
                val rel = relInput.text.toString().trim()
                val nm = nameInput.text.toString().trim()
                if (rel.isEmpty() || nm.isEmpty()) {
                    Toast.makeText(
                        this,
                        if (isEnglish) "Please enter both relation and name" else "कृपया नाते आणि नाव दोन्ही लिहा",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                val currentList = getFamilyList()
                if (existing != null && editIndex != null && editIndex in currentList.indices) {
                    currentList[editIndex] = existing.copy(
                        relation = rel,
                        name = nm,
                        emoji = selectedEmoji
                    )
                } else {
                    val newId = "fam_${System.currentTimeMillis()}"
                    currentList.add(FamilyMember(newId, rel, nm, selectedEmoji, newId))
                }
                saveFamilyList(currentList)
                Toast.makeText(this, if (isEnglish) "Saved!" else "सेव्ह झाले!", Toast.LENGTH_SHORT).show()
                switchTab(1)
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "रद्द", null)
            .show()
    }

    // ==================== TAB 2: LEARN (ANIMALS, LETTERS, NUMBERS) ====================

    private val fruitCards by lazy { listOf(
        LearnCard("🍎", "सफरचंद • Apple", "हे फळ आहे, सफरचंद!", "This is a fruit, Apple!", "#FECACA"),
        LearnCard("🍌", "केळं • Banana", "हे फळ आहे, केळं!", "This is a fruit, Banana!", "#FEF08A"),
        LearnCard("🥭", "आंबा • Mango", "हे फळ आहे, आंबा!", "This is a fruit, Mango!", "#FDE68A"),
        LearnCard("🍇", "द्राक्षे • Grapes", "हे फळ आहे, द्राक्षे!", "This is a fruit, Grapes!", "#DDD6FE"),
        LearnCard("🍊", "संत्रं • Orange", "हे फळ आहे, संत्रं!", "This is a fruit, Orange!", "#FFEDD5"),
        LearnCard("🍉", "कलिंगड • Watermelon", "हे फळ आहे, कलिंगड!", "This is a fruit, Watermelon!", "#DCFCE7"),
        LearnCard("🍍", "अननस • Pineapple", "हे फळ आहे, अननस!", "This is a fruit, Pineapple!", "#FEF9C3"),
        LearnCard("🍓", "स्ट्रॉबेरी • Strawberry", "हे फळ आहे, स्ट्रॉबेरी!", "This is a fruit, Strawberry!", "#FBCFE8"),
        LearnCard("🥥", "नारळ • Coconut", "हे फळ आहे, नारळ!", "This is a fruit, Coconut!", "#E2E8F0"),
        LearnCard("🍒", "चेरी • Cherry", "हे फळ आहे, चेरी!", "This is a fruit, Cherry!", "#FCE7F3")
    ) }

    private val birdEmojis = setOf("🦜", "🦚", "🐓", "🐦", "🦆", "🦉")

    private val foodCards by lazy { listOf(
        LearnCard("🥟", "मोदक • Modak", "हा मोदक! बाप्पाचा आवडता खाऊ!", "This is a Modak!", "#FEF9C3"),
        LearnCard("🫓", "पुरणपोळी • Puran Poli", "ही गोड पुरणपोळी!", "This is Puran Poli!", "#FFEDD5"),
        LearnCard("🟠", "लाडू • Ladoo", "हा गोल गोल लाडू!", "This is a Ladoo!", "#FED7AA"),
        LearnCard("🍔", "वडापाव • Vada Pav", "हा वडापाव!", "This is Vada Pav!", "#FECACA"),
        LearnCard("🍛", "पोहे • Poha", "हे गरम गरम पोहे!", "This is Poha!", "#FEF08A"),
        LearnCard("🥨", "जिलेबी • Jalebi", "ही गोड जिलेबी!", "This is Jalebi!", "#FDE68A"),
        LearnCard("🥛", "दूध • Milk", "हे दूध! दूध पी बाळा!", "This is Milk!", "#E0F2FE"),
        LearnCard("🍲", "वरण भात • Dal Rice", "हा वरण भात!", "This is Dal Rice!", "#DCFCE7")
    ) }

    private val weekCards by lazy { listOf(
        LearnCard("📅", "सोमवार", "आज सोमवार!", "Monday!", "#FECACA"),
        LearnCard("📅", "मंगळवार", "आज मंगळवार!", "Tuesday!", "#FFEDD5"),
        LearnCard("📅", "बुधवार", "आज बुधवार!", "Wednesday!", "#FEF9C3"),
        LearnCard("📅", "गुरुवार", "आज गुरुवार!", "Thursday!", "#DCFCE7"),
        LearnCard("📅", "शुक्रवार", "आज शुक्रवार!", "Friday!", "#DBEAFE"),
        LearnCard("📅", "शनिवार", "आज शनिवार!", "Saturday!", "#EDE9FE"),
        LearnCard("📅", "रविवार", "आज रविवार!", "Sunday!", "#FCE7F3")
    ) }

    private val monthCards by lazy { listOf(
        LearnCard("🗓️", "1 • January", "January", "January", "#FECACA"),
        LearnCard("🗓️", "2 • February", "February", "February", "#FFEDD5"),
        LearnCard("🗓️", "3 • March", "March", "March", "#FEF9C3"),
        LearnCard("🗓️", "4 • April", "April", "April", "#DCFCE7"),
        LearnCard("🗓️", "5 • May", "May", "May", "#DBEAFE"),
        LearnCard("🗓️", "6 • June", "June", "June", "#EDE9FE"),
        LearnCard("🗓️", "7 • July", "July", "July", "#FCE7F3"),
        LearnCard("🗓️", "8 • August", "August", "August", "#FECACA"),
        LearnCard("🗓️", "9 • September", "September", "September", "#FFEDD5"),
        LearnCard("🗓️", "10 • October", "October", "October", "#FEF9C3"),
        LearnCard("🗓️", "11 • November", "November", "November", "#DCFCE7"),
        LearnCard("🗓️", "12 • December", "December", "December", "#DBEAFE")
    ) }

    private val otherEmojis = setOf("🦋", "🚗", "🚂", "🌸", "🌙")

    // res/drawable-nodpi मध्ये pic_*.jpg असेल तर खरा फोटो दाखवतो
    private fun addRealPhoto(container: LinearLayout, emoji: String): Boolean {
        val name = when (emoji) {
            "🏢" -> "pic_building"
            "🍋" -> "pic_lemon"
            "🐭" -> "pic_mouse"
            "🎋" -> "pic_sugarcane"
            "🪷" -> "pic_lotus"
            "🖍️" -> "pic_chalk"
            "🙏" -> "pic_ganpati"
            "🏠" -> "pic_house"
            "⚽" -> "pic_ball"
            "🐟" -> "pic_fish"
            "🍦" -> "pic_icecream"
            "🃏" -> "pic_joker"
            "🪁" -> "pic_kite"
            "🌙" -> "pic_moon"
            "🪺" -> "pic_nest"
            "👑" -> "pic_queen"
            "🐰" -> "pic_rabbit"
            "☀️" -> "pic_sun"
            "🚂" -> "pic_train"
            "☂️" -> "pic_umbrella"
            "🚐" -> "pic_van"
            "⌚" -> "pic_watch"
            "🎶" -> "pic_xylophone"
            "🐃" -> "pic_yak"
            "🦓" -> "pic_zebra"
            "🚗" -> "pic_car"
            "🦋" -> "pic_butterfly"
            "🌸" -> "pic_flower"
            "🐑" -> "pic_sheep"
            "🐸" -> "pic_frog"
            "🥟" -> "pic_modak"
            "🫓" -> "pic_puranpoli"
            "🟠" -> "pic_ladoo"
            "🍔" -> "pic_vadapav"
            "🍛" -> "pic_poha"
            "🥨" -> "pic_jalebi"
            "🥛" -> "pic_milk"
            "🍲" -> "pic_varanbhat"
            "🦁" -> "pic_lion"
            "🐘" -> "pic_elephant"
            "🐶" -> "pic_dog"
            "🐱" -> "pic_cat"
            "🐄" -> "pic_cow"
            "🦜" -> "pic_parrot"
            "🦚" -> "pic_peacock"
            "🐓" -> "pic_rooster"
            "🐦" -> "pic_sparrow"
            "🦆" -> "pic_duck"
            "🦉" -> "pic_owl"
            "🍎" -> "pic_apple"
            "🍌" -> "pic_banana"
            "🥭" -> "pic_mango"
            "🍇" -> "pic_grapes"
            "🍊" -> "pic_orange"
            "🍉" -> "pic_watermelon"
            "🍍" -> "pic_pineapple"
            "🍓" -> "pic_strawberry"
            "🥥" -> "pic_coconut"
            "🍒" -> "pic_cherry"
            else -> return false
        }
        val resId = getDrawableResId(name)
        if (resId == 0) return false
        // मोठे फोटो लहान करून वाचतो, म्हणजे अ‍ॅप बंद पडणार नाही
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, opts)
        var sample = 1
        while (Math.max(opts.outWidth, opts.outHeight) / sample > 600) sample *= 2
        val bmp = BitmapFactory.decodeResource(resources, resId,
            BitmapFactory.Options().apply { inSampleSize = sample }) ?: return false
        container.addView(ImageView(this).apply {
            setImageBitmap(bmp)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = GradientDrawable().apply { cornerRadius = 24f }
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 110.dp())
        })
        return true
    }

    private fun buildLearnView(): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(2.dp(), 0, 2.dp(), 6.dp())
        }

        val subTabs = listOf(
            Pair(if (isEnglish) "🐾 Animals" else "🐾 प्राणी", 0),
            Pair(if (isEnglish) "🐦 Birds" else "🐦 पक्षी", 5),
            Pair(if (isEnglish) "🍎 Fruits" else "🍎 फळे", 4),
            Pair(if (isEnglish) "🚗 Things" else "🚗 वस्तू", 3),
            Pair(if (isEnglish) "🔤 A B C" else "🔤 अ आ इ", 1),
            Pair(if (isEnglish) "🔢 1 2 3" else "🔢 १ २ ३", 2),
            Pair(if (isEnglish) "🌟 VEER spelling" else "🌟 वीर नाव शिकू", 6),
            Pair(if (isEnglish) "❤️ Whose Veer?" else "❤️ वीर कोणाचा?", 7),
            Pair(if (isEnglish) "🥟 Food" else "🥟 खाऊ ओळखा", 8),
            Pair(if (isEnglish) "📅 Days" else "📅 वार", 9),
            Pair("🗓️ Months", 10)
        )

        // तीन-तीन टॅबच्या दोन ओळी
        subRow.orientation = LinearLayout.VERTICAL
        val tabRows = List(4) { LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 2.dp(), 0, 2.dp())
        } }
        tabRows.forEach { subRow.addView(it) }

        for ((position, tab) in subTabs.withIndex()) {
            val (label, subIdx) = tab
            val active = (currentLearnSubTab == subIdx)
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
                setPadding(6.dp(), 8.dp(), 6.dp(), 8.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (active) "#0284C7" else "#E2E8F0"))
                    cornerRadius = 20f
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(3.dp(), 0, 3.dp(), 0)
                }
                setOnClickListener {
                    currentLearnSubTab = subIdx
                    switchTab(2)
                }
            }
            tabRows[position / 3].addView(chip)
        }
        wrapper.addView(subRow)

        val cards = when (currentLearnSubTab) {
            1 -> if (isEnglish) enLetters else mrLetters
            2 -> numberCards
            3 -> animalCards.filter { it.emoji in otherEmojis }
            4 -> fruitCards
            8 -> foodCards
            9 -> weekCards
            10 -> monthCards
            5 -> animalCards.filter { it.emoji in birdEmojis }
            else -> animalCards.filterNot { it.emoji in otherEmojis || it.emoji in birdEmojis || it.emoji == "🍎" || it.emoji == "🍌" }
        }

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2.dp(), 2.dp(), 2.dp(), 12.dp())
        }

        when (currentLearnSubTab) {
            6 -> renderNameSpelling(list)
            7 -> renderWhoseVeer(list)
            else -> renderCardRows(list, cards)
        }

        scroll.addView(list)
        wrapper.addView(scroll)
        return wrapper
    }

    // वीरच्या नावाचं spelling: अक्षर ऐकणे आणि क्रमाने टच करणे
    private fun renderNameSpelling(list: LinearLayout) {
        val letters = if (isEnglish) listOf("V", "E", "E", "R") else listOf("वी", "र")
        val name = if (isEnglish) "Veer" else "वीर"
        val colors = listOf("#FCA5A5", "#FCD34D", "#86EFAC", "#93C5FD")

        fun tile(letter: String, color: String) = TextView(this).apply {
            text = letter
            textSize = 46f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            background = GradientDrawable().apply { setColor(Color.parseColor(color)); cornerRadius = 32f }
            layoutParams = LinearLayout.LayoutParams(0, 100.dp(), 1f).apply { setMargins(4.dp(), 8.dp(), 4.dp(), 8.dp()) }
        }
        fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun button(label: String, action: () -> Unit) = TextView(this).apply {
            text = label
            textSize = 18f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(12.dp(), 14.dp(), 12.dp(), 14.dp())
            background = GradientDrawable().apply { setColor(Color.parseColor("#7C3AED")); cornerRadius = 40f }
            setOnClickListener { action() }
        }

        val top = row()
        val tiles = letters.mapIndexed { i, l -> tile(l, colors[i]).also { t ->
            t.setOnClickListener { speak(l) }
            top.addView(t)
        } }
        list.addView(top)

        var running = false
        list.addView(button(if (isEnglish) "🔊 Spell my name" else "🔊 माझं नाव ऐका") {
            if (running) return@button
            running = true
            tiles.forEachIndexed { i, t ->
                t.postDelayed({
                    if (t.isAttachedToWindow) {
                        speak(letters[i])
                        t.animate().scaleX(1.2f).scaleY(1.2f).setDuration(250)
                            .withEndAction { t.animate().scaleX(1f).scaleY(1f).setDuration(250).start() }.start()
                    }
                }, i * 1200L)
            }
            list.postDelayed({
                running = false
                if (list.isAttachedToWindow) speak(name)
            }, letters.size * 1200L)
        })

        // खेळ: खालची अक्षरं क्रमाने टच करा
        val answer = TextView(this).apply {
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(0, 16.dp(), 0, 4.dp())
        }
        val bottom = row()
        var next = 0
        fun newRound() {
            next = 0
            answer.text = letters.joinToString("  ") { "_" }
            bottom.removeAllViews()
            letters.indices.shuffled().forEach { i ->
                val t = tile(letters[i], colors[i])
                t.setOnClickListener {
                    if (next < letters.size && letters[i] == letters[next]) {
                        speak(letters[i])
                        t.visibility = View.INVISIBLE
                        next++
                        answer.text = letters.indices.joinToString("  ") { if (it < next) letters[it] else "_" }
                        if (next == letters.size) t.postDelayed({
                            if (answer.isAttachedToWindow) speak(if (isEnglish) "Well done! Veer!" else "शाब्बास! वीर!")
                        }, 900L)
                    } else {
                        speak(if (isEnglish) "Try again" else "पुन्हा प्रयत्न कर")
                    }
                }
                bottom.addView(t)
            }
        }
        list.addView(answer)
        list.addView(bottom)
        list.addView(button(if (isEnglish) "🔁 Play again" else "🔁 पुन्हा खेळू") { newRound() })
        newRound()
    }

    // वीर कोणाचा? कोणतंही उत्तर निवडलं तरी शाबासकी
    private fun renderWhoseVeer(list: LinearLayout) {
        fun label(t: String, size: Float) = TextView(this).apply {
            text = t
            textSize = size
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            setPadding(8.dp(), 10.dp(), 8.dp(), 10.dp())
        }
        // रेकॉर्ड केलेला आईचा आवाज असेल तर तो, नाहीतर गोड आवाजात प्रश्न
        fun askSweetly() {
            if (recordingVoiceKey != null || playSavedVoice("whose_veer") || !isTtsReady) return
            tts?.setPitch(1.4f)
            tts?.setSpeechRate(0.75f)
            tts?.speak(if (isEnglish) "Veeeer, whose sweet boy are you?" else "वीर बाळा, तू कोणाचा रे? मम्मीचा, की पप्पांचा?",
                TextToSpeech.QUEUE_FLUSH, null, "whose_veer")
        }
        list.addView(label(if (isEnglish) "🔊 Whose boy is Veer?" else "🔊 वीर कोणाचा?", 26f).apply {
            setOnClickListener { askSweetly() }
            postDelayed({ if (isAttachedToWindow) askSweetly() }, 500L)
        })
        val result = label("", 30f)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun choose(view: View, line: String) {
            result.text = "❤️ $line ❤️"
            speak(line)
            view.animate().scaleX(1.12f).scaleY(1.12f).setDuration(200)
                .withEndAction { view.animate().scaleX(1f).scaleY(1f).setDuration(200).start() }.start()
        }
        fun choice(photo: String, title: String, color: String, line: String) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(8.dp(), 12.dp(), 8.dp(), 8.dp())
                background = GradientDrawable().apply { setColor(Color.parseColor(color)); cornerRadius = 32f }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(5.dp(), 5.dp(), 5.dp(), 5.dp()) }
            }
            box.addView(ImageView(this).apply {
                setImageResource(getDrawableResId(photo))
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 150.dp())
            })
            box.addView(label(title, 22f))
            box.setOnClickListener { choose(it, line) }
            row.addView(box)
        }
        choice("aai_seema", if (isEnglish) "Mummy" else "मम्मी", "#FBCFE8", if (isEnglish) "Veer is Mummy's boy!" else "वीर मम्मीचा!")
        choice("baba_prathamesh", if (isEnglish) "Pappa" else "पप्पा", "#BFDBFE", if (isEnglish) "Veer is Pappa's boy!" else "वीर पप्पांचा!")
        list.addView(row)
        list.addView(label(if (isEnglish) "🤗 Both!" else "🤗 दोघांचा!", 24f).apply {
            background = GradientDrawable().apply { setColor(Color.parseColor("#FDE68A")); cornerRadius = 40f }
            setOnClickListener { choose(it, if (isEnglish) "Veer belongs to both Mummy and Pappa!" else "वीर मम्मी आणि पप्पा दोघांचा!") }
        })
        list.addView(result)
        val recording = recordingVoiceKey == "whose_veer"
        list.addView(label(if (recording) "⏹️ रेकॉर्डिंग थांबवा" else "🎙️ आईच्या आवाजात प्रश्न रेकॉर्ड करा", 16f).apply {
            setOnClickListener {
                toggleVoiceRecording("whose_veer")
                if (recordingVoiceKey == "whose_veer") text = "⏹️ रेकॉर्डिंग थांबवा"
            }
        })
    }

    private fun renderCardRows(list: LinearLayout, cards: List<LearnCard>) {
        var i = 0
        while (i < cards.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 3.dp(), 0, 3.dp())
            }
            for (col in 0..1) {
                if (i + col < cards.size) {
                    val card = cards[i + col]
                    val box = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(8.dp(), 14.dp(), 8.dp(), 14.dp())
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor(card.bgHex))
                            cornerRadius = 32f
                            setStroke(4, Color.WHITE)
                        }
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(5.dp(), 3.dp(), 5.dp(), 3.dp())
                        }
                        setOnClickListener {
                            if (card.emoji == "🎉" || card.emoji == "🎂") {
                                try {
                                    toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                                } catch (_: Exception) { }
                            }
                            // खरे आवाज फक्त प्राणी आणि पक्षी टॅबमध्ये
                            val animalTab = currentTab == 2 && (currentLearnSubTab == 0 || currentLearnSubTab == 5)
                            if (currentTab == 2 && currentLearnSubTab == 10) speakEnglish(card.enSpeech)
                            else if (!(animalTab && playAnimalSound(card.emoji))) speak(if (isEnglish) card.enSpeech else card.mrSpeech)
                        }
                        if (card.photoKey != null) {
                            setOnLongClickListener {
                                launchPhotoPicker(card.photoKey)
                                true
                            }
                        }
                    }

                    if (!addRealPhoto(box, card.emoji)) addAvatarOrEmoji(box, card.photoKey, card.emoji)

                    val nameView = TextView(this).apply {
                        text = card.title
                        textSize = 15f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor("#1F2937"))
                        gravity = Gravity.CENTER
                        setPadding(0, 6.dp(), 0, 0)
                    }
                    box.addView(nameView)
                    row.addView(box)
                }
            }
            list.addView(row)
            i += 2
        }
    }

    // ==================== TAB 3: PLAY (COLORS + DRAWING) ====================

    private fun buildPlayView(): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(2.dp(), 0, 2.dp(), 6.dp())
        }

        val playTabs = listOf(
            Triple("🎨", if (isEnglish) "Colors" else "रंग", 0),
            Triple("🐾", if (isEnglish) "Animals" else "प्राणी", 1),
            Triple("👪", if (isEnglish) "Family" else "कुटुंब", 2),
            Triple("🔺", if (isEnglish) "Shapes" else "आकार", 3),
            Triple("✏️", if (isEnglish) "Draw" else "चित्र", 4)
        )

        for ((em, label, subIdx) in playTabs) {
            val active = (currentPlaySubTab == subIdx)
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(2.dp(), 6.dp(), 2.dp(), 6.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (active) "#DB2777" else "#FFFFFF"))
                    cornerRadius = 22f
                    if (!active) setStroke(2, Color.parseColor("#E2E8F0"))
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(2.dp(), 0, 2.dp(), 0)
                }
                setOnClickListener {
                    animatePop(this)
                    currentPlaySubTab = subIdx
                    switchTab(3)
                }
            }
            chip.addView(TextView(this).apply {
                text = em
                textSize = 15f
                gravity = Gravity.CENTER
            })
            chip.addView(TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
            })
            subRow.addView(chip)
        }
        wrapper.addView(subRow)

        val body = when (currentPlaySubTab) {
            0 -> buildColorQuizView()
            1 -> buildAnimalQuizView()
            2 -> buildFamilyQuizView()
            3 -> buildShapesCountQuizView()
            else -> buildDrawingView()
        }
        body.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
        wrapper.addView(body)
        return wrapper
    }

    private fun addAvatarOrEmoji(container: LinearLayout, photoKey: String?, emoji: String) {
        val photoFile = photoKey?.let { File(filesDir, "$it.jpg") }
        if (photoFile != null && photoFile.exists()) {
            val bmp = BitmapFactory.decodeFile(photoFile.absolutePath)
            if (bmp != null) {
                val imgView = ImageView(this).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.WHITE)
                    }
                    clipToOutline = true
                    layoutParams = LinearLayout.LayoutParams(86.dp(), 86.dp())
                }
                container.addView(imgView)
                return
            }
        }
        val defaultDrawableName = when (photoKey) {
            "photo_seema" -> "aai_seema"
            "photo_prathamesh" -> "baba_prathamesh"
            "photo_harsha" -> "attya_harsha"
            "photo_sweety" -> "mavshi_sweety"
            "photo_dhani" -> "sister_dhani"
            "photo_aaji" -> "aaji"
            "photo_ajoba" -> "ajoba"
            "photo_jui" -> "attya_jui"
            else -> null
        }
        if (defaultDrawableName != null) {
            val defaultRes = getDrawableResId(defaultDrawableName)
            if (defaultRes != 0) {
                val imgView = ImageView(this).apply {
                    setImageResource(defaultRes)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.WHITE)
                    }
                    clipToOutline = true
                    layoutParams = LinearLayout.LayoutParams(86.dp(), 86.dp())
                }
                container.addView(imgView)
                return
            }
        }
        val emojiView = TextView(this).apply {
            text = emoji
            textSize = 44f
            gravity = Gravity.CENTER
        }
        container.addView(emojiView)
    }

    private fun launchPhotoPicker(key: String) {
        pendingPhotoKey = key
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PICK_PHOTO)
        } catch (_: Exception) {
            Toast.makeText(this, "गॅलरी उघडता आली नाही.", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_AUDIO && resultCode == RESULT_OK) {
            val uri = data?.data
            val key = pendingAudioKey
            pendingAudioKey = null
            if (uri != null && key != null && saveAudioFromUri(key, uri)) {
                Toast.makeText(
                    this,
                    if (isEnglish) "🎵 MP3 song saved!" else "🎵 MP3 गाणे सेव्ह झाले!",
                    Toast.LENGTH_SHORT
                ).show()
                switchTab(4)
            } else {
                Toast.makeText(
                    this,
                    if (isEnglish) "Could not save audio." else "गाणे सेव्ह करता आले नाही.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }
        if (requestCode == REQ_PICK_PHOTO && resultCode == RESULT_OK) {
            val uri = data?.data
            val key = pendingPhotoKey
            if (uri != null && key != null) {
                if (saveScaledPhotoFromUri(uri, key)) {
                    Toast.makeText(this, if (isEnglish) "Photo added!" else "फोटो जोडला!", Toast.LENGTH_SHORT).show()
                    switchTab(currentTab)
                } else {
                    Toast.makeText(this, if (isEnglish) "Could not load photo" else "फोटो जोडता आला नाही", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveScaledPhotoFromUri(uri: Uri, key: String): Boolean {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > 700) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            var bmp = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return false

            val orientation = contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_180 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270
            ) {
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
            }

            val size = minOf(bmp.width, bmp.height)
            val x = (bmp.width - size) / 2
            val y = if (bmp.height > bmp.width) (bmp.height - size) / 6 else 0
            val square = Bitmap.createBitmap(bmp, x, y, size, size)
            val finalBmp = Bitmap.createScaledBitmap(square, 400, 400, true)

            val outFile = File(filesDir, "$key.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun getSavedAddress(): String =
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ADDRESS, "") ?: ""

    private fun showAddressDialog() {
        val input = EditText(this).apply {
            hint = "उदा. Room 1002, Panchamukhi Building, Bhandup West"
            setText(getSavedAddress())
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "🏠 Save Home Address" else "🏠 घरचा पूर्ण पत्ता सेव्ह करा")
            .setView(box)
            .setPositiveButton(if (isEnglish) "Save" else "सेव्ह करा") { _, _ ->
                getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_ADDRESS, input.text.toString().trim())
                    .apply()
                Toast.makeText(this, if (isEnglish) "Saved!" else "पत्ता सेव्ह झाला!", Toast.LENGTH_SHORT).show()
                switchTab(currentTab)
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "रद्द", null)
            .show()
    }

    private fun buildColorQuizView(): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(8.dp(), 6.dp(), 8.dp(), 8.dp())
        }

        quizPromptText = TextView(this).apply {
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            setPadding(10.dp(), 4.dp(), 10.dp(), 4.dp())
        }

        quizFeedbackText = TextView(this).apply {
            text = if (isEnglish) "Tap the right color!" else "रंगावर टच कर बाळ!"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#059669"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 8.dp())
        }

        layout.addView(quizPromptText)
        layout.addView(quizFeedbackText)

        var i = 0
        while (i < quizColors.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (col in 0..2) {
                val idx = i + col
                if (idx < quizColors.size) {
                    val item = quizColors[idx]
                    val circleBtn = TextView(this).apply {
                        text = if (isEnglish) item.enName else "${item.mrName}\n${item.enName}"
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(if (item.enName == "Yellow" || item.enName == "White") Color.BLACK else Color.WHITE)
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.parseColor(item.hex))
                            setStroke(6, Color.parseColor("#CBD5E1"))
                        }
                        layoutParams = LinearLayout.LayoutParams(100.dp(), 100.dp()).apply {
                            setMargins(5.dp(), 5.dp(), 5.dp(), 5.dp())
                        }
                        setOnClickListener { onQuizColorTapped(idx) }
                    }
                    row.addView(circleBtn)
                }
            }
            layout.addView(row)
            i += 3
        }

        pickNewQuizColor()
        return layout
    }

    private fun pickNewQuizColor() {
        targetColorIndex = (0 until quizColors.size).random()
        val target = quizColors[targetColorIndex]
        if (isEnglish) {
            quizPromptText.text = "Veer, where is '${target.enName}'?"
            speak("Veer, where is ${target.enName} color? Tap it!")
        } else {
            quizPromptText.text = "वीर, '${target.mrName}' रंग कुठे आहे?"
            speak("वीर, ${target.mrName} रंग कुठे आहे? टच कर बरं!")
        }
    }

    private fun onQuizColorTapped(tappedIndex: Int) {
        val tapped = quizColors[tappedIndex]
        if (tappedIndex == targetColorIndex) {
            awardStar(if (isEnglish) "🎉 Great job Veer! +1 ⭐" else "🎉 शाब्बास वीर! +१ ⭐")
            if (isEnglish) {
                quizFeedbackText.text = "🎉 Great job Veer! +1 ⭐"
                speak("Great job Veer! That is ${tapped.enName} color!")
            } else {
                quizFeedbackText.text = "🎉 शाब्बास वीर! +१ ⭐"
                speak("शाब्बास वीर! अगदी बरोबर! हा ${tapped.mrName} रंग आहे!")
            }
            quizPromptText.postDelayed({ if (currentTab == 3 && currentPlaySubTab == 0) pickNewQuizColor() }, 2200)
        } else {
            val target = quizColors[targetColorIndex]
            if (isEnglish) {
                quizFeedbackText.text = "Try again Veer! 😊"
                speak("That is ${tapped.enName} Veer! Let's find ${target.enName}!")
            } else {
                quizFeedbackText.text = "पुन्हा प्रयत्न कर वीर! 😊"
                speak("हा ${tapped.mrName} रंग आहे वीर! चल, ${target.mrName} रंग शोधूया!")
            }
        }
    }

    private fun makeQuizHeader(promptText: String, feedbackInit: String, onRepeat: () -> Unit): Triple<LinearLayout, TextView, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(12.dp(), 10.dp(), 12.dp(), 10.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFDF7"))
                cornerRadius = 28f
                setStroke(4, Color.WHITE)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6.dp(), 2.dp(), 6.dp(), 12.dp()) }
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pText = TextView(this).apply {
            text = promptText
            textSize = 18f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val speakBtn = TextView(this).apply {
            text = "🔊"
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DB2777"))
            }
            layoutParams = LinearLayout.LayoutParams(40.dp(), 40.dp()).apply {
                setMargins(8.dp(), 0, 0, 0)
            }
            setOnClickListener {
                animatePop(this)
                onRepeat()
            }
        }
        topRow.addView(pText)
        topRow.addView(speakBtn)
        val fText = TextView(this).apply {
            text = feedbackInit
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#059669"))
            setPadding(0, 4.dp(), 0, 0)
        }
        box.addView(topRow)
        box.addView(fText)
        return Triple(box, pText, fText)
    }

    private fun buildAnimalQuizView(): View {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(6.dp(), 4.dp(), 6.dp(), 12.dp())
        }
        var target = animalQuizItems.random()
        val promptHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val gridHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(promptHolder)
        root.addView(gridHolder)

        fun ask(item: AnimalQuizItem) {
            speak(if (isEnglish) "Veer, who says ${item.enSound}?" else "वीर, ${item.mrSound} असं कोण बोलतं?")
        }

        fun renderRound(excludeId: String?) {
            val pool = if (excludeId != null) animalQuizItems.filter { it.id != excludeId } else animalQuizItems
            target = pool.random()
            val options = (listOf(target) + animalQuizItems.filter { it.id != target.id }.shuffled().take(3)).shuffled()

            promptHolder.removeAllViews()
            val promptStr = if (isEnglish) "Who says \"${target.enSound}\"?" else "\"${target.mrSound}\" कोण बोलतं?"
            val (box, _, fText) = makeQuizHeader(
                promptStr,
                if (isEnglish) "Tap the animal!" else "प्राण्यावर टच कर बाळ!"
            ) { ask(target) }
            promptHolder.addView(box)

            gridHolder.removeAllViews()
            var i = 0
            while (i < options.size) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (c in 0..1) {
                    val animal = options[i + c]
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(12.dp(), 22.dp(), 12.dp(), 22.dp())
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor(animal.bgHex))
                            cornerRadius = 32f
                            setStroke(5, Color.WHITE)
                        }
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(6.dp(), 6.dp(), 6.dp(), 6.dp())
                        }
                        setOnClickListener {
                            animatePop(this)
                            if (animal.id == target.id) {
                                fText.text = if (isEnglish) "🎉 Yay! ${animal.enName}! +1 ⭐" else "🎉 शाब्बास! ${animal.mrName}! +१ ⭐"
                                awardStar()
                                speak(if (isEnglish) "Great job Veer! ${animal.enName} says ${animal.enSound}!" else "शाब्बास वीर! ${animal.mrName} ${animal.mrSound} बोलतो!")
                                postDelayed({ if (currentTab == 3 && currentPlaySubTab == 1) renderRound(target.id) }, 2200)
                            } else {
                                fText.text = if (isEnglish) "Try again Veer! 😊" else "पुन्हा प्रयत्न कर वीर! 😊"
                                speak(if (isEnglish) "That is ${animal.enName}! Who says ${target.enSound}?" else "हा ${animal.mrName} आहे! ${target.mrSound} कोण बोलतं?")
                            }
                        }
                    }
                    if (!addRealPhoto(card, animal.emoji)) card.addView(TextView(this).apply { text = animal.emoji; textSize = 52f; gravity = Gravity.CENTER })
                    card.addView(TextView(this).apply {
                        text = if (isEnglish) animal.enName else animal.mrName
                        textSize = 17f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor("#1E293B"))
                        setPadding(0, 6.dp(), 0, 0)
                    })
                    row.addView(card)
                }
                gridHolder.addView(row)
                i += 2
            }
            ask(target)
        }

        renderRound(null)
        scroll.addView(root)
        return scroll
    }

    private fun buildFamilyQuizView(): View {
        val family = getFamilyList()
        if (family.isEmpty()) {
            return TextView(this).apply {
                text = if (isEnglish) "Add family members in Family tab first!" else "आधी कुटुंब टॅबमध्ये सदस्य जोडा!"
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(20.dp(), 40.dp(), 20.dp(), 20.dp())
                setTextColor(Color.parseColor("#475569"))
            }
        }
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(6.dp(), 4.dp(), 6.dp(), 12.dp())
        }
        var target = family.random()
        val promptHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val gridHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(promptHolder)
        root.addView(gridHolder)

        fun ask(m: FamilyMember) {
            speak(if (isEnglish) "Veer, where did ${spokenName(m)} go?" else "वीर, ${whereGone(m)} ${spokenName(m)}? शोध बरं!")
        }

        fun renderRound(excludeId: String?) {
            val pool = if (excludeId != null && family.size > 1) family.filter { it.id != excludeId } else family
            target = pool.random()
            val options = (listOf(target) + family.filter { it.id != target.id }.shuffled().take(3)).shuffled()

            promptHolder.removeAllViews()
            val promptStr = if (isEnglish) "Veer, where did ${spokenName(target)} go?" else "वीर, ${whereGone(target)} ${spokenName(target)}?"
            val (box, _, fText) = makeQuizHeader(
                promptStr,
                if (isEnglish) "Find the photo!" else "ओळख पाहू कोण आहे?"
            ) { ask(target) }
            promptHolder.addView(box)

            gridHolder.removeAllViews()
            var i = 0
            while (i < options.size) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (c in 0..1) {
                    if (i + c < options.size) {
                        val m = options[i + c]
                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            setPadding(10.dp(), 16.dp(), 10.dp(), 16.dp())
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor(cardColors[(i + c) % cardColors.size]))
                                cornerRadius = 32f
                                setStroke(5, Color.WHITE)
                            }
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                setMargins(6.dp(), 6.dp(), 6.dp(), 6.dp())
                            }
                            setOnClickListener {
                                animatePop(this)
                                if (m.id == target.id) {
                                    fText.text = if (isEnglish) "🎉 Yes! ${spokenName(m)}! +1 ⭐" else "🎉 शाब्बास वीर! ${spokenName(m)}! +१ ⭐"
                                    awardStar()
                                    speak(if (isEnglish) "Great job Veer! That is ${spokenName(m)}!" else "शाब्बास वीर! बरोबर, ${spokenName(m)}!")
                                    postDelayed({ if (currentTab == 3 && currentPlaySubTab == 2) renderRound(target.id) }, 2200)
                                } else {
                                    fText.text = if (isEnglish) "Try again Veer! 😊" else "पुन्हा प्रयत्न कर वीर! 😊"
                                    speak(if (isEnglish) "That is ${spokenName(m)}! Let's find ${spokenName(target)}!" else "हे तर ${spokenName(m)}! चल, ${spokenName(target)} शोधूया!")
                                }
                            }
                        }
                        addAvatarOrEmoji(card, m.photoKey, m.emoji)
                        card.addView(TextView(this).apply {
                            text = m.relation
                            textSize = 12f
                            gravity = Gravity.CENTER
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.parseColor("#6D28D9"))
                            setPadding(0, 6.dp(), 0, 0)
                        })
                        row.addView(card)
                    }
                }
                gridHolder.addView(row)
                i += 2
            }
            ask(target)
        }

        renderRound(null)
        scroll.addView(root)
        return scroll
    }

    private fun buildShapesCountQuizView(): View {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(6.dp(), 4.dp(), 6.dp(), 12.dp())
        }
        val promptHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bodyHolder = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        root.addView(promptHolder)
        root.addView(bodyHolder)

        var shapeMode = true
        lateinit var renderNext: () -> Unit

        renderNext = {
            promptHolder.removeAllViews()
            bodyHolder.removeAllViews()
            if (shapeMode) {
                val target = shapeQuizItems.random()
                val options = (listOf(target) + shapeQuizItems.filter { it.id != target.id }.shuffled().take(3)).shuffled()
                val promptStr = if (isEnglish) "Where is the ${target.enName}?" else "${target.mrName} कुठे आहे?"
                val askShape = {
                    speak(if (isEnglish) "Veer, where is the ${target.enName}?" else "वीर, ${target.mrName} कुठे आहे? टच कर!")
                }
                val (box, _, fText) = makeQuizHeader(
                    promptStr,
                    if (isEnglish) "Tap the right shape!" else "बरोबर आकार निवड!",
                    askShape
                )
                promptHolder.addView(box)

                var i = 0
                while (i < options.size) {
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for (c in 0..1) {
                        val s = options[i + c]
                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            setPadding(12.dp(), 18.dp(), 12.dp(), 18.dp())
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor(s.bgHex))
                                cornerRadius = 32f
                                setStroke(5, Color.WHITE)
                            }
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                setMargins(6.dp(), 6.dp(), 6.dp(), 6.dp())
                            }
                            setOnClickListener {
                                animatePop(this)
                                if (s.id == target.id) {
                                    fText.text = if (isEnglish) "🎉 Yes! ${s.enName}! +1 ⭐" else "🎉 शाब्बास! ${s.mrName}! +१ ⭐"
                                    awardStar()
                                    speak(if (isEnglish) "Great job Veer! That is a ${s.enName}!" else "शाब्बास वीर! हा ${s.mrName} आहे!")
                                    shapeMode = false
                                    postDelayed({ if (currentTab == 3 && currentPlaySubTab == 3) renderNext() }, 2200)
                                } else {
                                    fText.text = if (isEnglish) "Try again Veer! 😊" else "पुन्हा प्रयत्न कर वीर! 😊"
                                    speak(if (isEnglish) "That is a ${s.enName}! Find the ${target.enName}!" else "हा ${s.mrName} आहे! ${target.mrName} शोधूया!")
                                }
                            }
                        }
                        card.addView(ShapeBadgeView(this, s.id, Color.parseColor(s.colorHex)).apply {
                            layoutParams = LinearLayout.LayoutParams(72.dp(), 72.dp())
                        })
                        card.addView(TextView(this).apply {
                            text = if (isEnglish) s.enName else s.mrName
                            textSize = 16f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.parseColor("#1E293B"))
                            setPadding(0, 8.dp(), 0, 0)
                        })
                        row.addView(card)
                    }
                    bodyHolder.addView(row)
                    i += 2
                }
                askShape()
            } else {
                val answer = (1..5).random()
                val emoji = countEmojis.random()
                val options = (listOf(answer) + (1..5).filter { it != answer }.shuffled().take(3)).shuffled()
                val askCount = {
                    speak(if (isEnglish) "Veer, how many are there? Count them!" else "वीर, हे किती आहेत? मोजून दाखव बरं!")
                }
                val (box, _, fText) = makeQuizHeader(
                    if (isEnglish) "How many are there?" else "हे किती आहेत? मोज!",
                    if (isEnglish) "Tap the right number!" else "बरोबर संख्या निवड!",
                    askCount
                )
                promptHolder.addView(box)

                val displayBox = TextView(this).apply {
                    text = List(answer) { emoji }.joinToString("  ")
                    textSize = 36f
                    gravity = Gravity.CENTER
                    setPadding(12.dp(), 18.dp(), 12.dp(), 18.dp())
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = 28f
                        setStroke(4, Color.parseColor("#FDE68A"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(6.dp(), 0, 6.dp(), 12.dp()) }
                }
                bodyHolder.addView(displayBox)

                var i = 0
                while (i < options.size) {
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for (c in 0..1) {
                        val n = options[i + c]
                        val card = TextView(this).apply {
                            text = if (isEnglish) "$n" else "${mrDigits[n]} ($n)"
                            textSize = 30f
                            gravity = Gravity.CENTER
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.parseColor("#1E293B"))
                            setPadding(10.dp(), 22.dp(), 10.dp(), 22.dp())
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor(cardColors[(i + c) % cardColors.size]))
                                cornerRadius = 32f
                                setStroke(5, Color.WHITE)
                            }
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                setMargins(6.dp(), 6.dp(), 6.dp(), 6.dp())
                            }
                            setOnClickListener {
                                animatePop(this)
                                if (n == answer) {
                                    fText.text = if (isEnglish) "🎉 Correct! $answer! +1 ⭐" else "🎉 शाब्बास! ${mrDigits[answer]}! +१ ⭐"
                                    awardStar()
                                    speak(if (isEnglish) "Great job Veer! There are $answer!" else "शाब्बास वीर! अगदी बरोबर! ${mrDigits[answer]} आहेत!")
                                    shapeMode = true
                                    postDelayed({ if (currentTab == 3 && currentPlaySubTab == 3) renderNext() }, 2200)
                                } else {
                                    fText.text = if (isEnglish) "Count again Veer! 😊" else "पुन्हा मोजून बघ वीर! 😊"
                                    speak(if (isEnglish) "Let's count again Veer!" else "परत एकदा मोजूया वीर!")
                                }
                            }
                        }
                        row.addView(card)
                    }
                    bodyHolder.addView(row)
                    i += 2
                }
                askCount()
            }
        }

        renderNext()
        scroll.addView(root)
        return scroll
    }

    private fun saveDrawingBitmap(bitmap: Bitmap): Boolean {
        return try {
            val fileName = "veer_drawing_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/VeerSchool")
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    return true
                }
                false
            } else {
                val outFile = File(filesDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun buildDrawingView(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val drawPad = DrawingView(this).apply {
            // FrameLayout च्या आत असल्याने पूर्ण उंची द्यावी लागते
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Stencil tracing bar
        val stencilScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(4.dp(), 2.dp(), 4.dp(), 6.dp())
        }
        val stencilRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        stencilRow.addView(TextView(this).apply {
            text = if (isEnglish) "Trace: " else "गिरवा: "
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#64748B"))
        })
        val stencilBtns = mutableListOf<TextView>()
        drawingStencils.forEachIndexed { idx, st ->
            val btn = TextView(this).apply {
                text = if (isEnglish) st.enLabel else st.mrLabel
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setPadding(10.dp(), 5.dp(), 10.dp(), 5.dp())
                setTextColor(if (idx == 0) Color.WHITE else Color.parseColor("#334155"))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (idx == 0) "#7C3AED" else "#FFFFFF"))
                    cornerRadius = 18f
                    setStroke(2, Color.parseColor("#E2E8F0"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    34.dp()
                ).apply { setMargins(3.dp(), 0, 3.dp(), 0) }
                setOnClickListener {
                    drawPad.setStencilGlyph(st.glyph)
                    stencilBtns.forEachIndexed { j, b ->
                        val active = (j == idx)
                        b.setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
                        b.background = GradientDrawable().apply {
                            setColor(Color.parseColor(if (active) "#7C3AED" else "#FFFFFF"))
                            cornerRadius = 18f
                            setStroke(2, Color.parseColor("#E2E8F0"))
                        }
                    }
                    if (st.glyph.isNotEmpty() && st.id != "star" && st.id != "heart") {
                        speak(st.glyph)
                    }
                }
            }
            stencilBtns.add(btn)
            stencilRow.addView(btn)
        }
        stencilScroll.addView(stencilRow)
        container.addView(stencilScroll)

        val padFrame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFDF7"))
                cornerRadius = 24f
                setStroke(5, Color.WHITE)
            }
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(4.dp(), 0, 4.dp(), 6.dp()) }
        }
        padFrame.addView(drawPad)
        container.addView(padFrame)

        // Controls Dock
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8.dp(), 8.dp(), 8.dp(), 6.dp())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
            elevation = 6f
        }

        // Row 1: Colors + Rainbow + Eraser
        val colorScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val palette = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2.dp(), 2.dp(), 2.dp(), 6.dp())
        }

        for (c in quizColors) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(c.hex))
                    setStroke(4, Color.WHITE)
                }
                elevation = 3f
                layoutParams = LinearLayout.LayoutParams(38.dp(), 38.dp()).apply {
                    setMargins(4.dp(), 0, 4.dp(), 0)
                }
                setOnClickListener {
                    animatePop(this)
                    drawPad.setBrushColor(Color.parseColor(c.hex))
                    speak(if (isEnglish) c.enName else c.mrName)
                }
            }
            palette.addView(dot)
        }

        val rainbowBtn = TextView(this).apply {
            text = "🌈"
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FEF3C7"))
                setStroke(4, Color.parseColor("#EC4899"))
            }
            layoutParams = LinearLayout.LayoutParams(38.dp(), 38.dp()).apply {
                setMargins(4.dp(), 0, 4.dp(), 0)
            }
            setOnClickListener {
                animatePop(this)
                drawPad.enableRainbowBrush()
                speak(if (isEnglish) "Magic rainbow!" else "जादूचा इंद्रधनुष्य रंग!")
            }
        }
        palette.addView(rainbowBtn)

        val eraserBtn = TextView(this).apply {
            text = "🧽"
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FCE7F3"))
                setStroke(3, Color.parseColor("#DB2777"))
            }
            layoutParams = LinearLayout.LayoutParams(38.dp(), 38.dp()).apply {
                setMargins(4.dp(), 0, 4.dp(), 0)
            }
            setOnClickListener {
                animatePop(this)
                drawPad.enableEraser()
                speak(if (isEnglish) "Eraser" else "खोडरबर")
            }
        }
        palette.addView(eraserBtn)
        colorScroll.addView(palette)
        dock.addView(colorScroll)

        // Row 2: Brush Size + Undo + Clear + Save
        val toolRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val sizeBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(4.dp(), 2.dp(), 4.dp(), 2.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F1F5F9"))
                cornerRadius = 18f
            }
        }
        val sizes = listOf(12f to "●", 24f to "⬤", 40f to "⚫")
        val sizeBtns = mutableListOf<TextView>()
        sizes.forEachIndexed { idx, (px, sym) ->
            val sb = TextView(this).apply {
                text = sym
                textSize = when (idx) { 0 -> 10f; 1 -> 13f; else -> 16f }
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#1E293B"))
                background = GradientDrawable().apply {
                    setColor(if (idx == 1) Color.WHITE else Color.TRANSPARENT)
                    cornerRadius = 14f
                }
                layoutParams = LinearLayout.LayoutParams(34.dp(), 34.dp())
                setOnClickListener {
                    drawPad.setBrushSize(px)
                    sizeBtns.forEachIndexed { j, b ->
                        b.background = GradientDrawable().apply {
                            setColor(if (j == idx) Color.WHITE else Color.TRANSPARENT)
                            cornerRadius = 14f
                        }
                    }
                }
            }
            sizeBtns.add(sb)
            sizeBox.addView(sb)
        }
        toolRow.addView(sizeBox)

        toolRow.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })

        val undoBtn = TextView(this).apply {
            text = "↩️"
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E2E8F0"))
                cornerRadius = 18f
            }
            layoutParams = LinearLayout.LayoutParams(42.dp(), 38.dp()).apply {
                setMargins(0, 0, 6.dp(), 0)
            }
            setOnClickListener {
                animatePop(this)
                drawPad.undoLast()
            }
        }
        toolRow.addView(undoBtn)

        val clearBtn = TextView(this).apply {
            text = "🧹"
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FEE2E2"))
                cornerRadius = 18f
            }
            layoutParams = LinearLayout.LayoutParams(42.dp(), 38.dp()).apply {
                setMargins(0, 0, 6.dp(), 0)
            }
            setOnClickListener {
                animatePop(this)
                drawPad.clearCanvas()
                speak(if (isEnglish) "Clean page!" else "नवीन पान!")
            }
        }
        toolRow.addView(clearBtn)

        val saveBtn = TextView(this).apply {
            text = if (isEnglish) "💾 Save" else "💾 सेव्ह"
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(12.dp(), 6.dp(), 12.dp(), 6.dp())
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#059669"), Color.parseColor("#0F766E"))
            ).apply { cornerRadius = 18f }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                38.dp()
            )
            setOnClickListener {
                animatePop(this)
                val bmp = drawPad.exportBitmap()
                if (bmp != null && saveDrawingBitmap(bmp)) {
                    awardStar(if (isEnglish) "💾 Drawing saved! +1 ⭐" else "💾 चित्र सेव्ह झाले! +१ ⭐")
                } else {
                    Toast.makeText(this@MainActivity, if (isEnglish) "Could not save" else "सेव्ह करता आले नाही", Toast.LENGTH_SHORT).show()
                }
            }
        }
        toolRow.addView(saveBtn)
        dock.addView(toolRow)

        container.addView(dock)
        speak(if (isEnglish) "Veer, draw a magic picture!" else "वीर, आता जादूचं सुंदर चित्र काढ!")
        return container
    }

    // ==================== TAB 4: STORIES & POEMS ====================

    private fun buildStoryView(): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(2.dp(), 0, 2.dp(), 6.dp())
        }

        val subTabs = listOf(
            Pair(if (isEnglish) "📖 Stories" else "📖 गोष्टी", 0),
            Pair(if (isEnglish) "🎵 Poems" else "🎵 कविता", 1)
        )

        for ((label, subIdx) in subTabs) {
            val active = (currentStorySubTab == subIdx)
            val chip = TextView(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
                setPadding(6.dp(), 8.dp(), 6.dp(), 8.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (active) "#6366F1" else "#E2E8F0"))
                    cornerRadius = 20f
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(4.dp(), 0, 4.dp(), 0)
                }
                setOnClickListener {
                    currentStorySubTab = subIdx
                    switchTab(4)
                }
            }
            subRow.addView(chip)
        }
        wrapper.addView(subRow)

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(6.dp(), 4.dp(), 6.dp(), 16.dp())
        }

        val stopBtn = TextView(this).apply {
            text = if (currentStorySubTab == 0) {
                if (isEnglish) "⏹️ Stop Story" else "⏹️ गोष्ट थांबवा"
            } else {
                if (isEnglish) "⏹️ Stop Poem" else "⏹️ कविता थांबवा"
            }
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(14.dp(), 10.dp(), 14.dp(), 10.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EF4444"))
                cornerRadius = 28f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(4.dp(), 0, 4.dp(), 12.dp()) }
            setOnClickListener { stopAllAudio() }
        }
        list.addView(stopBtn)

        if (currentStorySubTab == 0) {
            stories.forEachIndexed { idx, story ->
                val voiceKey = "story_${if (isEnglish) "en" else "mr"}_$idx"
                val hasSaved = voiceFile(voiceKey).exists()
                val waveView = MusicWaveView(this, Color.parseColor("#0284C7")).apply {
                    layoutParams = LinearLayout.LayoutParams(26.dp(), 22.dp()).apply {
                        setMargins(8.dp(), 0, 0, 0)
                    }
                }
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(story.bgHex))
                        cornerRadius = 32f
                        setStroke(4, Color.WHITE)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(4.dp(), 6.dp(), 4.dp(), 6.dp()) }
                    setOnClickListener {
                        animatePop(this)
                        if (playSavedVoice(voiceKey)) {
                            activeWaveView?.stopAnimating()
                            activeWaveView = waveView
                            waveView.startAnimating()
                        } else {
                            activeWaveView?.stopAnimating()
                            activeWaveView = waveView
                            waveView.startAnimating()
                            speak(if (isEnglish) story.enText else story.mrText)
                        }
                    }
                }

                val topRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                topRow.addView(TextView(this).apply {
                    text = story.emoji
                    textSize = 40f
                    setPadding(0, 0, 14.dp(), 0)
                })

                val titleBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                titleBox.addView(TextView(this).apply {
                    text = if (isEnglish) story.enTitle else story.mrTitle
                    textSize = 18f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1E293B"))
                })

                titleBox.addView(TextView(this).apply {
                    text = if (hasSaved) {
                        if (getAudioKind(voiceKey) == "mp3") { if (isEnglish) "🎵 MP3 saved • Tap to play" else "🎵 MP3 गाणे तयार आहे • ऐकण्यासाठी टच करा" } else { if (isEnglish) "❤️ Mom's voice saved • Tap to play" else "❤️ आईचा आवाज तयार आहे • ऐकण्यासाठी टच करा" }
                    } else {
                        if (isEnglish) "🔊 Tap to listen" else "🔊 गोष्ट ऐकण्यासाठी टच करा"
                    }
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#475569"))
                    setPadding(0, 3.dp(), 0, 0)
                })

                topRow.addView(titleBox)
                topRow.addView(waveView)
                card.addView(topRow)
                addVoiceControlRow(card, voiceKey)
                list.addView(card)
            }
        } else {
            val poems = if (isEnglish) enPoems else mrPoems
            poems.forEachIndexed { idx, poem ->
                val voiceKey = "poem_${if (isEnglish) "en" else "mr"}_$idx"
                val hasSaved = voiceFile(voiceKey).exists()
                val hasBundled = getRawResId(poem.rawResName) != 0
                val waveView = MusicWaveView(this, Color.parseColor("#6366F1")).apply {
                    layoutParams = LinearLayout.LayoutParams(26.dp(), 22.dp()).apply {
                        setMargins(8.dp(), 0, 0, 0)
                    }
                }
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(poem.bgHex))
                        cornerRadius = 32f
                        setStroke(4, Color.WHITE)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(4.dp(), 6.dp(), 4.dp(), 6.dp()) }
                    setOnClickListener {
                        animatePop(this)
                        if (playSavedVoice(voiceKey) || playBundledRawAudio(poem.rawResName)) {
                            activeWaveView?.stopAnimating()
                            activeWaveView = waveView
                            waveView.startAnimating()
                        } else {
                            activeWaveView?.stopAnimating()
                            activeWaveView = waveView
                            waveView.startAnimating()
                            recitePoem(poem.lines)
                        }
                    }
                }

                val topRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                topRow.addView(TextView(this).apply {
                    text = poem.emoji
                    textSize = 38f
                    setPadding(0, 0, 12.dp(), 0)
                })

                val titleBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                titleBox.addView(TextView(this).apply {
                    text = poem.title
                    textSize = 18f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1E293B"))
                })

                titleBox.addView(TextView(this).apply {
                    text = if (hasSaved) {
                        if (getAudioKind(voiceKey) == "mp3") { if (isEnglish) "🎵 MP3 saved • Tap to play" else "🎵 MP3 गाणे तयार आहे • ऐकण्यासाठी टच करा" } else { if (isEnglish) "❤️ Mom's voice saved • Tap to play" else "❤️ आईचा आवाज तयार आहे • ऐकण्यासाठी टच करा" }
                    } else if (hasBundled) {
                        if (isEnglish) "🎶 Song ready • Tap to play" else "🎶 गाणे तयार आहे • ऐकण्यासाठी टच करा"
                    } else {
                        if (isEnglish) "🔊 Tap to recite" else "🔊 गोड आवाजात कविता ऐका"
                    }
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#475569"))
                    setPadding(0, 2.dp(), 0, 0)
                })

                topRow.addView(titleBox)
                topRow.addView(waveView)
                card.addView(topRow)

                card.addView(View(this).apply {
                    setBackgroundColor(Color.argb(170, 255, 255, 255))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        2
                    ).apply { setMargins(0, 10.dp(), 0, 10.dp()) }
                })

                card.addView(TextView(this).apply {
                    text = poem.lines
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#334155"))
                    setLineSpacing(4f, 1.15f)
                })

                addVoiceControlRow(card, voiceKey)
                list.addView(card)
            }
        }

        scroll.addView(list)
        wrapper.addView(scroll)
        return wrapper
    }

    override fun onStop() {
        stopAllAudio()
        tts?.stop()
        super.onStop()
    }

    override fun onDestroy() {
        stopAllAudio()
        tts?.stop()
        tts?.shutdown()
        toneGen?.release()
        super.onDestroy()
    }

    private class ConfettiView(context: Context) : View(context) {
        private data class Piece(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int, val size: Float)
        private val pieces = mutableListOf<Piece>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val palette = intArrayOf(
            Color.parseColor("#EF4444"),
            Color.parseColor("#F59E0B"),
            Color.parseColor("#22C55E"),
            Color.parseColor("#3B82F6"),
            Color.parseColor("#EC4899"),
            Color.parseColor("#A855F7")
        )
        private var animator: ValueAnimator? = null

        fun burst() {
            pieces.clear()
            val w = if (width > 0) width.toFloat() else 900f
            for (i in 0..29) {
                pieces.add(
                    Piece(
                        x = (0.1f + Math.random().toFloat() * 0.8f) * w,
                        y = -20f - (Math.random().toFloat() * 140f),
                        vx = (Math.random().toFloat() - 0.5f) * 9f,
                        vy = 7f + Math.random().toFloat() * 11f,
                        color = palette[i % palette.size],
                        size = 14f + Math.random().toFloat() * 14f
                    )
                )
            }
            animator?.cancel()
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1600L
                addUpdateListener {
                    val h = if (height > 0) height.toFloat() else 1600f
                    for (p in pieces) {
                        p.x += p.vx
                        p.y += p.vy
                        p.vy += 0.25f
                        if (p.y > h + 60f) p.y = h + 80f
                    }
                    invalidate()
                }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        pieces.clear()
                        invalidate()
                    }
                })
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            for (p in pieces) {
                paint.color = p.color
                canvas.drawCircle(p.x, p.y, p.size / 2f, paint)
            }
        }
    }

    private class MusicWaveView(context: Context, color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private var phase = 0f
        private var running = false
        private var animator: ValueAnimator? = null

        fun startAnimating() {
            running = true
            animator?.cancel()
            animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
                duration = 750L
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener {
                    phase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun stopAnimating() {
            running = false
            animator?.cancel()
            animator = null
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!running) return
            val bars = 4
            val w = width.toFloat()
            val h = height.toFloat()
            val barW = w / 7f
            val gap = barW
            for (i in 0 until bars) {
                val frac = 0.28f + 0.72f * Math.abs(Math.sin((phase + i * 0.9f).toDouble())).toFloat()
                val left = i * (barW + gap)
                val top = h * (1f - frac)
                canvas.drawRoundRect(RectF(left, top, left + barW, h), barW / 2f, barW / 2f, paint)
            }
        }
    }

    private class ShapeBadgeView(context: Context, private val shapeId: String, color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w / 2f
            val cy = h / 2f
            val r = Math.min(w, h) * 0.42f
            when (shapeId) {
                "circle" -> canvas.drawCircle(cx, cy, r, paint)
                "square" -> canvas.drawRoundRect(RectF(cx - r, cy - r, cx + r, cy + r), r * 0.22f, r * 0.22f, paint)
                "triangle" -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy + r * 0.85f)
                        lineTo(cx - r, cy + r * 0.85f)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
                "star" -> {
                    val path = Path()
                    val inner = r * 0.45f
                    for (i in 0 until 10) {
                        val angle = Math.toRadians((i * 36 - 90).toDouble())
                        val rad = if (i % 2 == 0) r else inner
                        val px = cx + (rad * Math.cos(angle)).toFloat()
                        val py = cy + (rad * Math.sin(angle)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    canvas.drawPath(path, paint)
                }
                "heart" -> {
                    val path = Path().apply {
                        moveTo(cx, cy + r * 0.85f)
                        cubicTo(cx - r * 1.25f, cy + r * 0.1f, cx - r * 1.1f, cy - r * 0.95f, cx, cy - r * 0.35f)
                        cubicTo(cx + r * 1.1f, cy - r * 0.95f, cx + r * 1.25f, cy + r * 0.1f, cx, cy + r * 0.85f)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
    }

    private class DrawingView(context: Context) : View(context) {
        private data class DrawPoint(val x: Float, val y: Float, val hue: Float)
        private data class Stroke(val mode: String, val color: Int, val width: Float, val points: MutableList<DrawPoint>)

        private val strokes = mutableListOf<Stroke>()
        private var activeStroke: Stroke? = null
        private var currentMode = "color"
        private var currentColor = Color.parseColor("#EF4444")
        private var currentWidth = 24f
        private var hue = 0f
        private var stencilGlyph = ""

        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val clearXfer = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        private val stencilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 100, 116, 139)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        fun setBrushColor(color: Int) {
            currentMode = "color"
            currentColor = color
        }

        fun enableRainbowBrush() {
            currentMode = "rainbow"
        }

        fun enableEraser() {
            currentMode = "eraser"
        }

        fun setBrushSize(sizePx: Float) {
            currentWidth = sizePx
        }

        fun setStencilGlyph(glyph: String) {
            stencilGlyph = glyph
            invalidate()
        }

        fun undoLast() {
            if (strokes.isNotEmpty()) {
                strokes.removeAt(strokes.lastIndex)
                invalidate()
            }
        }

        fun clearCanvas() {
            strokes.clear()
            activeStroke = null
            invalidate()
        }

        fun exportBitmap(): Bitmap? {
            if (width <= 0 || height <= 0) return null
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            draw(c)
            return bmp
        }

        private fun drawStrokeOn(canvas: Canvas, s: Stroke) {
            val pts = s.points
            if (pts.isEmpty()) return
            strokePaint.strokeWidth = s.width
            strokePaint.xfermode = if (s.mode == "eraser") clearXfer else null
            dotPaint.xfermode = if (s.mode == "eraser") clearXfer else null

            if (pts.size == 1) {
                dotPaint.color = when (s.mode) {
                    "eraser" -> Color.BLACK
                    "rainbow" -> Color.HSVToColor(floatArrayOf(pts[0].hue, 0.92f, 0.95f))
                    else -> s.color
                }
                canvas.drawCircle(pts[0].x, pts[0].y, s.width / 2f, dotPaint)
                return
            }

            if (s.mode == "rainbow") {
                for (i in 1 until pts.size) {
                    strokePaint.color = Color.HSVToColor(floatArrayOf(pts[i].hue, 0.92f, 0.95f))
                    canvas.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, strokePaint)
                }
            } else {
                strokePaint.color = if (s.mode == "eraser") Color.BLACK else s.color
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                }
                canvas.drawPath(path, strokePaint)
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            // Warm cream background
            canvas.drawColor(Color.parseColor("#FFFDF7"))

            // Faint tracing stencil underneath strokes
            if (stencilGlyph.isNotEmpty()) {
                val size = Math.min(width, height) * 0.58f
                stencilPaint.textSize = size
                val fm = stencilPaint.fontMetrics
                val baseline = (height / 2f) - ((fm.ascent + fm.descent) / 2f)
                canvas.drawText(stencilGlyph, width / 2f, baseline, stencilPaint)
            }

            // Dedicated offscreen layer so eraser NEVER removes background or stencil
            val saveCount = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
            for (s in strokes) drawStrokeOn(canvas, s)
            activeStroke?.let { drawStrokeOn(canvas, it) }
            canvas.restoreToCount(saveCount)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    hue = (hue + 8f) % 360f
                    val w = if (currentMode == "eraser") Math.max(36f, currentWidth + 16f) else currentWidth
                    activeStroke = Stroke(currentMode, currentColor, w, mutableListOf(DrawPoint(event.x, event.y, hue)))
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    hue = (hue + 6f) % 360f
                    activeStroke?.points?.add(DrawPoint(event.x, event.y, hue))
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    activeStroke?.let { strokes.add(it) }
                    activeStroke = null
                    invalidate()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
