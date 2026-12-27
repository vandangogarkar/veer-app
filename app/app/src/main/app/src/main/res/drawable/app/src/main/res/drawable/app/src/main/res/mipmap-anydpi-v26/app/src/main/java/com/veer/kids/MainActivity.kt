package com.veer.kids

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ExifInterface
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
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
    private var pendingPhotoKey: String? = null

    private lateinit var mrLangBtn: TextView
    private lateinit var enLangBtn: TextView
    private lateinit var contentFrame: FrameLayout
    private lateinit var quizPromptText: TextView
    private lateinit var quizFeedbackText: TextView
    private var targetColorIndex = 0

    private val dp by lazy { resources.displayMetrics.density }
    private fun Int.dp() = (this * dp).toInt()

    companion object {
        private const val PREFS = "veer_prefs"
        private const val KEY_ADDRESS = "home_address"
        private const val REQ_PICK_PHOTO = 202
    }

    private data class LearnCard(
        val emoji: String,
        val title: String,
        val mrSpeech: String,
        val enSpeech: String,
        val bgHex: String,
        val photoKey: String? = null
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

    private val animalCards = listOf(
        LearnCard("👩", "आई सीमा\nMom Seema", "ही आपली गोड आई सीमा आहे! वीरची लाडकी आई!", "This is sweet Mom Seema! Veer's loving mommy!", "#FCE7F3", "photo_seema"),
        LearnCard("👨", "बाबा प्रथमेश\nDad Prathamesh", "हे आपले हिरो बाबा प्रथमेश आहेत! वीरचे लाडके बाबा!", "This is hero Dad Prathamesh! Veer's loving daddy!", "#DBEAFE", "photo_prathamesh"),
        LearnCard("👩‍🦰", "हर्षा आत्या\nHarsha Attya", "ही वीरची लाडकी हर्षा आत्या आहे! ती वीरचे खूप लाड करते!", "This is Veer's loving Harsha Attya! She loves Veer so much!", "#FFE4E6", "photo_harsha"),
        LearnCard("👧", "धानी\nDhani", "ही गोड धानी आहे! वीरची लाडकी बहीण आणि खेळायची मैत्रीण!", "This is sweet Dhani! Veer's cute sister and best friend!", "#F3E8FF", "photo_dhani"),
        LearnCard("🦋", "फुलपाखरू • Butterfly", "छान रंगीत फुलपाखरू! उडतं आकाशात!", "Pretty colorful Butterfly! Flying high!", "#FFEDD5"),
        LearnCard("🌸", "फूल • Flower", "छान सुगंधी फूल!", "Pretty colorful Flower!", "#DCFCE7"),
        LearnCard("🦁", "सिंह • Lion", "वीर, हा सिंह आहे! जंगलाचा राजा!", "Veer, this is a Lion! King of the jungle! Roar!", "#FDE68A"),
        LearnCard("🐘", "हत्ती • Elephant", "हा मोठा हत्ती दादा आहे! सोंड हलवतो!", "This is a big Elephant! Look at his long trunk!", "#BFDBFE"),
        LearnCard("🐶", "कुत्रा • Dog", "हा गोड कुत्रा आहे! भो भो!", "This is a cute Dog! Woof woof!", "#FED7AA"),
        LearnCard("🐱", "मांजर • Cat", "ही छान मांजर आहे! म्याऊँ म्याऊँ!", "This is a lovely Cat! Meow meow!", "#FBCFE8"),
        LearnCard("🐄", "गाय • Cow", "ही गाय आहे वीर! ती दूध देते!", "This is a Cow Veer! Moo moo!", "#DDD6FE"),
        LearnCard("🍎", "सफरचंद • Apple", "लाल लाल सफरचंद! गोड आणि ताजे!", "Red red Apple! Sweet and yummy!", "#FECACA"),
        LearnCard("🍌", "केळं • Banana", "पिवळं पिवळं केळं! खूप छान!", "Yellow Banana! Healthy and tasty!", "#FEF08A"),
        LearnCard("🚗", "गाडी • Car", "झूम झूम गाडी आली वीर! पीप पीप!", "Zoom zoom Car! Beep beep!", "#BAE6FD"),
        LearnCard("🚂", "रेल्वे • Train", "छुक छुक रेल्वे गाडी चालली!", "Choo choo Train is coming!", "#A7F3D0"),
        LearnCard("🌙", "चांदोबा • Moon", "चांदोबा मामा आकाशात चमकत आहे!", "Look at the bright Moon in the sky!", "#E0E7FF")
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
        LearnCard("🔟", "१० • Ten", "१०, दहा! शाब्बास वीर!", "Ten! 10! Great job Veer!", "#E0E7FF")
    )

    private val quizColors = listOf(
        ColorItem("लाल", "Red", "#EF4444"),
        ColorItem("निळा", "Blue", "#3B82F6"),
        ColorItem("पिवळा", "Yellow", "#FACC15"),
        ColorItem("हिरवा", "Green", "#22C55E"),
        ColorItem("केशरी", "Orange", "#F97316"),
        ColorItem("जांभळा", "Purple", "#A855F7")
    )

    private val stories = listOf(
        StoryItem(
            "🎁",
            "हर्षा आत्याचं सरप्राईज",
            "Harsha Attya's Surprise",
            "आज वीर खूप खुश होता! कारण लाडकी हर्षा आत्या वीरसाठी गोड खाऊ आणि सुंदर खेळणी घेऊन आली! हर्षा आत्याने वीरला खूप लाड केले आणि आई सीमा, बाबा प्रथमेश व धानीसोबत सर्वांनी छान मज्जा केली!",
            "Veer was super happy today! Loving Harsha Attya brought yummy treats and fun toys for Veer! Harsha Attya hugged Veer and everyone, Mom Seema, Dad Prathamesh, and Dhani had a wonderful time together!",
            "#FFE4E6"
        ),
        StoryItem(
            "🎈",
            "वीर आणि धानीची मज्जा",
            "Veer and Dhani's Fun",
            "रविवारचा दिवस होता! वीरच्या घरी गोड धानी ताई आली! वीर आणि धानीने मिळून रंगीत फुगे उडवले आणि खेळण्यांचा मोठा किल्ला बनवला. आई सीमाने दोघांनाही गोड खाऊ दिला आणि छान गाणी गायली!",
            "It was a happy Sunday! Sweet Dhani came to Veer's home! Veer and Dhani played with colorful balloons and built a big toy castle. Mom Seema gave them yummy treats and sang lovely songs!",
            "#FFEDD5"
        ),
        StoryItem(
            "🌴",
            "वीर आणि श्रीवर्धनचा समुद्र",
            "Veer's Trip to Shrivardhan",
            "सुट्टीमध्ये छोटा वीर, आई सीमा आणि बाबा प्रथमेश आपल्या गावी भट्टीचा माळ, श्रीवर्धन, रायगडला गेले! तिथे निळा निळा समुद्र, मऊ वाळूचे किल्ले आणि उंच नारळाची झाडे होती. वीरने वाळूत सुंदर किल्ला बनवला आणि गोड नारळपाणी प्यायले!",
            "During holidays, little Veer, Mom Seema and Dad Prathamesh went to their village Bhatti Cha Mal in Shrivardhan, Raigad! There was a big blue sea, tall coconut trees, and soft sand. Veer built a sand castle and drank sweet coconut water!",
            "#A7F3D0"
        ),
        StoryItem(
            "🐰",
            "वीर आणि छोटा ससा",
            "Veer and Little Rabbit",
            "एक होता आपला छोटा वीर प्रथमेश गोगरकर आणि त्याचा मित्र मोती ससा. आई सीमाने वीरला छान खाऊ दिला आणि वीर मोती ससासोबत हिरव्या बागेत खेळायला गेला. मोती टुणटुण उड्या मारत होता आणि वीर खदखदून हसत होता!",
            "Once upon a time, little Veer Prathamesh Gogarkar went to the green garden with his friend Moti Rabbit. Mom Seema gave Veer a yummy snack. Moti hopped around happily and Veer laughed with joy!",
            "#FCE7F3"
        ),
        StoryItem(
            "🚂",
            "बाबा आणि वीरची रेल्वे",
            "Dad and Veer's Magic Train",
            "एक दिवस बाबा प्रथमेशने वीरसाठी एक जादूची छुक-छुक रेल्वे आणली. वीर त्या रेल्वेचा ड्रायव्हर झाला! पों पों भोंपू वाजवत रेल्वे भांडुपपासून श्रीवर्धनपर्यंत डोंगरातून, नदीवरून गेली. त्यात आई सीमा, बाबा प्रथमेश, हर्षा आत्या, धानी आणि हत्ती दादा पण बसले होते!",
            "One day, Dad Prathamesh brought a magic choo-choo train for Veer. Veer became the happy driver! Going beep beep, the train traveled from Bhandup to Shrivardhan with Mom Seema, Dad Prathamesh, Harsha Attya, Dhani, and Baby Elephant!",
            "#DBEAFE"
        ),
        StoryItem(
            "🐘",
            "वीर आणि हत्ती दादा",
            "Veer and Baby Elephant",
            "सकाळी सकाळी वीरच्या अंगणात एक गोड हत्ती दादा आला. वीरने आई सीमाला आणि धानीला बोलावून आणले! हत्ती दादाने सोंडेत थंडगार पाणी घेतले आणि फुलांवर फवारले. मग हत्ती दादाने वीरला पाठीवर बसवून बागेची सफर घडवली!",
            "One morning, a cute elephant came to Veer's garden. Veer called Mom Seema and Dhani to come and see! The elephant sprayed cool water on the flowers and gave Veer a fun ride!",
            "#D1FAE5"
        ),
        StoryItem(
            "🌙",
            "वीर, आई-बाबा आणि चांदोबा",
            "Veer, Mom-Dad & the Moon",
            "रात्र झाली, आकाशात चमकणारे तारे आले. आई सीमा आणि बाबा प्रथमेशसोबत वीर खिडकीतून चांदोबा मामाकडे पाहत होता. चांदोबा मामा हळूच हसला आणि म्हणाला, शुभरात्री बाळ वीर, आता मस्त गोड झोप घे!",
            "It was night and bright stars twinkled in the sky. Veer looked at the smiling moon with Mom Seema and Dad Prathamesh. The moon whispered softly, Good night sweet Veer, sleep tight!",
            "#E0E7FF"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (_: Exception) { }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FFF8E7"))
            setPadding(10.dp(), 12.dp(), 10.dp(), 10.dp())
        }

        // Cheerful Header
        val header = TextView(this).apply {
            text = "🌟 वीरची शाळा • Veer's School 🌟"
            textSize = 20f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E3A8A"))
        }

        val subHeader = TextView(this).apply {
            text = "वीर प्रथमेश गोगरकर • आई सीमा ❤️ बाबा प्रथमेश"
            textSize = 12f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#DB2777"))
            setPadding(0, 2.dp(), 0, 8.dp())
        }

        root.addView(header)
        root.addView(subHeader)

        // Language Toggle Row
        val langRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 8.dp())
        }

        mrLangBtn = TextView(this).apply {
            text = "🇮🇳 मराठी"
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(18.dp(), 6.dp(), 18.dp(), 6.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 8.dp(), 0) }
            setOnClickListener { setLanguageMode(false) }
        }

        enLangBtn = TextView(this).apply {
            text = "🇬🇧 English"
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(18.dp(), 6.dp(), 18.dp(), 6.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(8.dp(), 0, 0, 0) }
            setOnClickListener { setLanguageMode(true) }
        }

        langRow.addView(mrLangBtn)
        langRow.addView(enLangBtn)
        root.addView(langRow)
        updateLangButtons()

        // 4 Big Kid-Friendly Tabs
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 8.dp())
        }

        val tabs = listOf(
            Triple("🦁\nशिका/Learn", "#F59E0B", 0),
            Triple("🎨\nरंग/Colors", "#EC4899", 1),
            Triple("✏️\nचित्र/Draw", "#10B981", 2),
            Triple("📖\nगोष्ट/Story", "#6366F1", 3)
        )

        for ((label, colorHex, index) in tabs) {
            val btn = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(4.dp(), 8.dp(), 4.dp(), 8.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(colorHex))
                    cornerRadius = 24f
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(3.dp(), 0, 3.dp(), 0)
                }
                setOnClickListener { switchTab(index) }
            }
            tabBar.addView(btn)
        }
        root.addView(tabBar)

        contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        root.addView(contentFrame)

        setContentView(root)
        initTts()
        switchTab(0)
    }

    private fun updateLangButtons() {
        mrLangBtn.apply {
            setTextColor(if (!isEnglish) Color.WHITE else Color.parseColor("#1E293B"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (!isEnglish) "#EA580C" else "#E2E8F0"))
                cornerRadius = 30f
            }
        }
        enLangBtn.apply {
            setTextColor(if (isEnglish) Color.WHITE else Color.parseColor("#1E293B"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isEnglish) "#2563EB" else "#E2E8F0"))
                cornerRadius = 30f
            }
        }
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
        tts = TextToSpeech(this, { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                applyTtsLanguage()
                speak("नमस्कार वीर प्रथमेश गोगरकर! आई सीमा आणि बाबा प्रथमेशचा लाडका वीर!")
            } else {
                tts = TextToSpeech(this) { fallbackStatus ->
                    if (fallbackStatus == TextToSpeech.SUCCESS) {
                        isTtsReady = true
                        applyTtsLanguage()
                        speak("नमस्कार वीर प्रथमेश गोगरकर! आई सीमा आणि बाबा प्रथमेशचा लाडका वीर!")
                    }
                }
            }
        }, "com.google.android.tts")
    }

    private fun applyTtsLanguage() {
        if (!isTtsReady) return
        if (isEnglish) {
            var res = tts?.setLanguage(Locale("en", "IN"))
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
        tts?.setSpeechRate(0.90f)
        tts?.setPitch(1.08f)
    }

    private fun speak(text: String) {
        if (!isTtsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "veer_${System.currentTimeMillis()}")
    }

    private fun switchTab(index: Int) {
        currentTab = index
        tts?.stop()
        contentFrame.removeAllViews()
        when (index) {
            0 -> contentFrame.addView(buildLearnView())
            1 -> contentFrame.addView(buildColorQuizView())
            2 -> contentFrame.addView(buildDrawingView())
            3 -> contentFrame.addView(buildStoryView())
        }
    }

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
                "आई सीमा\nबाबा प्रथमेश",
                "माझ्या आईचं नाव सीमा आणि बाबांचं नाव प्रथमेश आहे!",
                "My mommy's name is Seema and daddy's name is Prathamesh!",
                "#FECACA",
                "photo_seema"
            ),
            LearnCard(
                "👩‍🦰",
                "लाडकी आत्या\nहर्षा (Harsha Attya)",
                "माझ्या लाडक्या आत्याचं नाव हर्षा आहे!",
                "My loving aunt's name is Harsha Attya!",
                "#FFE4E6",
                "photo_harsha"
            ),
            LearnCard(
                "👧",
                "लाडकी बहीण\nधानी (Dhani)",
                "माझ्या लाडक्या बहिणीचं नाव धानी आहे!",
                "My sweet sister's name is Dhani!",
                "#FFEDD5",
                "photo_dhani"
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
                "🎈",
                "आवडता खेळ\nMy Favorites",
                "वीरला धानीसोबत खेळायला, गाड्या चालवायला आणि चित्र काढायला खूप आवडते!",
                "Veer loves playing with Dhani, toy cars, trains, and drawing!",
                "#F3E8FF"
            ),
            LearnCard(
                "🙏",
                "चांगल्या सवयी\nGood Habits",
                "वीर रोज सकाळी आई, बाबा आणि हर्षा आत्याला नमस्कार करतो!",
                "Veer greets Mommy, Daddy, and Harsha Attya every morning!",
                "#DCFCE7"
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

    private fun buildLearnView(): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(2.dp(), 0, 2.dp(), 6.dp())
        }

        val subTabs = listOf(
            Pair(if (isEnglish) "🐾 Family/Pets" else "🐾 आपले/प्राणी", 0),
            Pair(if (isEnglish) "🔤 ABC" else "🔤 अ आ इ", 1),
            Pair(if (isEnglish) "🔢 123" else "🔢 १ २ ३", 2),
            Pair(if (isEnglish) "🪪 Veer" else "🪪 मी वीर", 3)
        )

        for ((label, subIdx) in subTabs) {
            val active = (currentLearnSubTab == subIdx)
            val chip = TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
                setPadding(4.dp(), 8.dp(), 4.dp(), 8.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (active) "#0284C7" else "#E2E8F0"))
                    cornerRadius = 20f
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(2.dp(), 0, 2.dp(), 0)
                }
                setOnClickListener {
                    currentLearnSubTab = subIdx
                    switchTab(0)
                }
            }
            subRow.addView(chip)
        }
        wrapper.addView(subRow)

        val cards = when (currentLearnSubTab) {
            1 -> if (isEnglish) enLetters else mrLetters
            2 -> numberCards
            3 -> getAboutVeerCards()
            else -> animalCards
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
                            speak(if (isEnglish) card.enSpeech else card.mrSpeech)
                        }
                        if (card.photoKey != null) {
                            setOnLongClickListener {
                                launchPhotoPicker(card.photoKey)
                                true
                            }
                        }
                    }

                    val photoFile = card.photoKey?.let { File(filesDir, "$it.jpg") }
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
                            box.addView(imgView)
                        } else {
                            box.addView(makeEmojiView(card.emoji))
                        }
                    } else {
                        box.addView(makeEmojiView(card.emoji))
                    }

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

        if (currentLearnSubTab == 0 || currentLearnSubTab == 3) {
            val photoBtn = TextView(this).apply {
                text = if (isEnglish) "📸 Add Family Photos (From Gallery)" else "📸 कुटुंबाचे खरे फोटो जोडा (गॅलरीतून)"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(12.dp(), 12.dp(), 12.dp(), 12.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#7C3AED"))
                    cornerRadius = 24f
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6.dp(), 10.dp(), 6.dp(), 4.dp()) }
                setOnClickListener { showPhotoTargetPicker() }
            }
            list.addView(photoBtn)
        }

        if (currentLearnSubTab == 3) {
            val editAddrBtn = TextView(this).apply {
                text = if (isEnglish) "✏️ Save Full Home Address (Private on Phone)" else "✏️ घरचा पूर्ण पत्ता सेव्ह करा (फक्त फोनवर)"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(12.dp(), 12.dp(), 12.dp(), 12.dp())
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
        }

        scroll.addView(list)
        wrapper.addView(scroll)
        return wrapper
    }

    private fun makeEmojiView(emoji: String): TextView {
        return TextView(this).apply {
            text = emoji
            textSize = 44f
            gravity = Gravity.CENTER
        }
    }

    private fun showPhotoTargetPicker() {
        val people = arrayOf(
            "👩‍🦰 हर्षा आत्या (Harsha Attya)",
            "👩 आई सीमा (Mom Seema)",
            "👨 बाबा प्रथमेश (Dad Prathamesh)",
            "👧 धानी (Dhani)",
            "👦 वीर (Veer)"
        )
        val keys = arrayOf(
            "photo_harsha",
            "photo_seema",
            "photo_prathamesh",
            "photo_dhani",
            "photo_veer"
        )
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "📸 Choose Person to Add Photo" else "📸 कोणाचा फोटो जोडायचा आहे?")
            .setItems(people) { _, which ->
                launchPhotoPicker(keys[which])
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "रद्द", null)
            .show()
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
        if (requestCode == REQ_PICK_PHOTO && resultCode == RESULT_OK) {
            val uri = data?.data
            val key = pendingPhotoKey
            if (uri != null && key != null) {
                if (saveScaledPhotoFromUri(uri, key)) {
                    Toast.makeText(this, if (isEnglish) "Photo added!" else "फोटो जोडला!", Toast.LENGTH_SHORT).show()
                    switchTab(0)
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
                switchTab(0)
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "रद्द", null)
            .show()
    }

    private fun buildColorQuizView(): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(8.dp(), 10.dp(), 8.dp(), 10.dp())
        }

        quizPromptText = TextView(this).apply {
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            setPadding(10.dp(), 8.dp(), 10.dp(), 6.dp())
        }

        quizFeedbackText = TextView(this).apply {
            text = if (isEnglish) "Tap the right color!" else "रंगावर टच कर बाळ!"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#059669"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12.dp())
        }

        layout.addView(quizPromptText)
        layout.addView(quizFeedbackText)

        var i = 0
        while (i < quizColors.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (col in 0..1) {
                val idx = i + col
                if (idx < quizColors.size) {
                    val item = quizColors[idx]
                    val circleBtn = TextView(this).apply {
                        text = if (isEnglish) item.enName else "${item.mrName}\n${item.enName}"
                        textSize = 18f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(if (item.enName == "Yellow") Color.BLACK else Color.WHITE)
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.parseColor(item.hex))
                            setStroke(6, Color.WHITE)
                        }
                        layoutParams = LinearLayout.LayoutParams(128.dp(), 128.dp()).apply {
                            setMargins(10.dp(), 8.dp(), 10.dp(), 8.dp())
                        }
                        setOnClickListener { onQuizColorTapped(idx) }
                    }
                    row.addView(circleBtn)
                }
            }
            layout.addView(row)
            i += 2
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
            try {
                toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 200)
            } catch (_: Exception) { }
            if (isEnglish) {
                quizFeedbackText.text = "🎉 Great job Veer!! 🌟"
                speak("Great job Veer! That is ${tapped.enName} color!")
            } else {
                quizFeedbackText.text = "🎉 शाब्बास वीर!! 🌟"
                speak("शाब्बास वीर! अगदी बरोबर! हा ${tapped.mrName} रंग आहे!")
            }
            quizPromptText.postDelayed({ pickNewQuizColor() }, 2400)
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

    private fun buildDrawingView(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val drawPad = DrawingView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        container.addView(drawPad)

        val palette = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(6.dp(), 10.dp(), 6.dp(), 6.dp())
            setBackgroundColor(Color.parseColor("#E2E8F0"))
        }

        for (c in quizColors) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(c.hex))
                    setStroke(4, Color.WHITE)
                }
                layoutParams = LinearLayout.LayoutParams(42.dp(), 42.dp()).apply {
                    setMargins(5.dp(), 0, 5.dp(), 0)
                }
                setOnClickListener {
                    drawPad.setBrushColor(Color.parseColor(c.hex))
                    speak(if (isEnglish) c.enName else c.mrName)
                }
            }
            palette.addView(dot)
        }

        val clearBtn = TextView(this).apply {
            text = "🧹"
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(12.dp(), 4.dp(), 12.dp(), 4.dp())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                42.dp()
            ).apply { setMargins(8.dp(), 0, 0, 0) }
            setOnClickListener {
                drawPad.clearCanvas()
                speak(if (isEnglish) "Clean page!" else "नवीन पान!")
            }
        }
        palette.addView(clearBtn)

        container.addView(palette)
        speak(if (isEnglish) "Veer, draw a pretty picture!" else "वीर, आता बोटाने सुंदर चित्र काढ!")
        return container
    }

    private fun buildStoryView(): View {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(6.dp(), 8.dp(), 6.dp(), 16.dp())
        }

        val stopBtn = TextView(this).apply {
            text = if (isEnglish) "⏹️ Stop Story" else "⏹️ गोष्ट थांबवा"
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
            setOnClickListener { tts?.stop() }
        }
        list.addView(stopBtn)

        for (story in stories) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(16.dp(), 18.dp(), 16.dp(), 18.dp())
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
                    speak(if (isEnglish) story.enText else story.mrText)
                }
            }

            val icon = TextView(this).apply {
                text = story.emoji
                textSize = 42f
                setPadding(0, 0, 14.dp(), 0)
            }

            val titleBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val title = TextView(this).apply {
                text = if (isEnglish) story.enTitle else story.mrTitle
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1E293B"))
            }

            val hint = TextView(this).apply {
                text = if (isEnglish) "🔊 Tap to listen" else "🔊 गोष्ट ऐकण्यासाठी टच करा"
                textSize = 13f
                setTextColor(Color.parseColor("#475569"))
                setPadding(0, 4.dp(), 0, 0)
            }

            titleBox.addView(title)
            titleBox.addView(hint)
            card.addView(icon)
            card.addView(titleBox)
            list.addView(card)
        }

        scroll.addView(list)
        return scroll
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        toneGen?.release()
        super.onDestroy()
    }

    private class DrawingView(context: Context) : View(context) {
        private val strokes = mutableListOf<Pair<Path, Paint>>()
        private var currentColor = Color.parseColor("#EF4444")
        private var currentPath = Path()
        private var currentPaint = makePaint(currentColor)

        private fun makePaint(color: Int) = Paint().apply {
            this.color = color
            isAntiAlias = true
            strokeWidth = 22f
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        fun setBrushColor(color: Int) {
            currentColor = color
            currentPaint = makePaint(color)
        }

        fun clearCanvas() {
            strokes.clear()
            currentPath.reset()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.parseColor("#FFFDF7"))
            for ((path, paint) in strokes) {
                canvas.drawPath(path, paint)
            }
            canvas.drawPath(currentPath, currentPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    currentPath = Path()
                    currentPath.moveTo(event.x, event.y)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    currentPath.lineTo(event.x, event.y)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    strokes.add(Pair(currentPath, currentPaint))
                    currentPath = Path()
                    currentPaint = makePaint(currentColor)
                    invalidate()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
