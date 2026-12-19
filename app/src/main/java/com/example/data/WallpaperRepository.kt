package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.R
import com.example.data.local.FavoriteWallpaperEntity
import com.example.data.local.SavedWallpaperEntity
import com.example.data.local.WallpaperDao
import com.example.engine.ProceduralWallpaperRenderer
import com.example.engine.WallpaperEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class WallpaperRepository(
    private val context: Context,
    private val dao: WallpaperDao
) {
    private val curatedCatalog: List<WallpaperItem> = listOf(
        // --- Latest Added Collection (50 Nature, Eagle, Tiger, Minimal, Abstract, Quotes & Warriors Wallpapers) ---
        WallpaperItem("guj_319", "Pastel Horizon Curve", "Soft Cream & Sky Gradient", WallpaperCategory.GRADIENTS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_319),
        WallpaperItem("guj_320", "Cyan Prism Ribbon", "Dark AMOLED Wave Mesh", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_320),
        WallpaperItem("guj_321", "Golden Alpine Cliffs", "Sunlit Snow Peaks", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_321),
        WallpaperItem("guj_322", "Petal Pastel Waves", "Translucent Color Silk", WallpaperCategory.GRADIENTS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_322),
        WallpaperItem("guj_323", "Alpenglow Summit", "Golden Peak & Dusk Sky", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_323),
        WallpaperItem("guj_324", "Crimson Cloud Peak", "Sunset Fire Over Snow", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_324),
        WallpaperItem("guj_325", "Glacier Lake Pines", "Winter Alpine Valley", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_325),
        WallpaperItem("guj_326", "Emerald Mountain View", "Fresh Green Valley", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_326),
        WallpaperItem("guj_327", "Blush Aqua Mist", "Soft Cloud Gradient", WallpaperCategory.GRADIENTS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_327),
        WallpaperItem("guj_328", "Frosted Glass Panels", "Clean Pastel Minimal", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_328),
        WallpaperItem("guj_329", "Sun Conure Parrot", "Dark Portrait Wildlife", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_329),
        WallpaperItem("guj_330", "Geometric Pinwheel", "Vivid Abstract Burst", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_330),
        WallpaperItem("guj_331", "Full Moon & Clouds", "Pure Black Night Sky", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_331),
        WallpaperItem("guj_332", "Midnight Snow Peak", "AMOLED Dark Mountain", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_332),
        WallpaperItem("guj_333", "Turquoise Glacier", "Snow Peak & Teal Lake", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_333),
        WallpaperItem("guj_334", "Rainbow River Stones", "Crystal Mountain Lake", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_334),
        WallpaperItem("guj_335", "Shadow Bald Eagle", "Intense Dark Portrait", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_335),
        WallpaperItem("guj_336", "Mount Kailash Dome", "Sacred Snow Peak", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_336),
        WallpaperItem("guj_337", "Monochrome Ridge", "Minimal Snow Summit", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_337),
        WallpaperItem("guj_338", "Neon Cyber Eagle", "Geometric Red & Cyan", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_338),
        WallpaperItem("guj_339", "Golden Stare Eagle", "Sharp Wildlife Close-Up", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_339),
        WallpaperItem("guj_340", "Pop Art Eagle Flight", "Blue & Crimson Stencil", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_340),
        WallpaperItem("guj_341", "Tiger in Golden Grass", "Piercing Amber Eyes", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_341),
        WallpaperItem("guj_342", "Noir Eagle Perch", "Black & White Portrait", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_342),
        WallpaperItem("guj_343", "Eagle Side Profile", "Monochrome Dark Art", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_343),
        WallpaperItem("guj_344", "Shadow Tiger Gaze", "Glowing Amber Portrait", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_344),
        WallpaperItem("guj_345", "Don't Care • Tiger", "Clean White Attitude Art", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_345),
        WallpaperItem("guj_346", "Tiger Splash Charge", "Wild Ice Water Action", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_346),
        WallpaperItem("guj_347", "Royal Tiger Rest", "Calm Golden Wildlife", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_347),
        WallpaperItem("guj_348", "Lava Ember Tiger", "Dark Fire Digital Art", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_348),
        WallpaperItem("guj_349", "Cyber Blue Tiger", "AMOLED Neon Portrait", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_349),
        WallpaperItem("guj_350", "Don't Stop Until Proud", "Misty Forest Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_350),
        WallpaperItem("guj_351", "Tiger Close-Up Gaze", "Crisp Wildlife Portrait", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_351),
        WallpaperItem("guj_352", "Your Ego Defines You", "Monochrome Tigers Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_352),
        WallpaperItem("guj_353", "Always On The Road", "Open Highway Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_353),
        WallpaperItem("guj_354", "Stay Strong Never Give Up", "Dark Brush Quote Art", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_354),
        WallpaperItem("guj_355", "Baahubali Armor", "Stormy Warrior Stance", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_355),
        WallpaperItem("guj_356", "Indigo Lattice Disc", "Square Geometric Minimal", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_356),
        WallpaperItem("guj_357", "Baahubali • The Epic", "Iconic Poster Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_357),
        WallpaperItem("guj_358", "Navy & Terracotta Split", "Minimal Line Ring Art", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_358),
        WallpaperItem("guj_359", "Twilight Alpine Glow", "Pink & Indigo Ridge", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_359),
        WallpaperItem("guj_360", "Focus On Your Goal", "Dark Lioness Motivation", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_360),
        WallpaperItem("guj_361", "Green & Blue Diagonal", "Flat Flag Split Minimal", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_361),
        WallpaperItem("guj_362", "Blue Mesh Sun", "Minimal Grid & Yellow Disc", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_362),
        WallpaperItem("guj_363", "Roaring Tiger Canvas", "Dark Oil Painting Art", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_363),
        WallpaperItem("guj_364", "Indigo Lattice Phone", "Tall Geometric Minimal", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_364),
        WallpaperItem("guj_365", "Baahubali Royal Guard", "Armored Warrior Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_365),
        WallpaperItem("guj_366", "Baahubali Royal Attire", "Teal & Crimson Silk", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_366),
        WallpaperItem("guj_367", "Baahubali • Beginning", "Classic Sword Poster", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_367),
        WallpaperItem("guj_368", "Baahubali Elephant Leap", "Iconic Action Scene", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_368),

        // --- Earlier Added Collection (26 Shri Krishna & Devayat Bodar Wallpapers) ---
        WallpaperItem("guj_293", "શ્રી કૃષ્ણ • ગોલ્ડન", "Peaceful Golden Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_293),
        WallpaperItem("guj_294", "કૃષ્ણ અને વાછરડું", "Divine Floral Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_294),
        WallpaperItem("guj_295", "Devayat Bodar Ahir", "White Attire & Sword", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_295),
        WallpaperItem("guj_296", "શંખનાદ • મહાભારત", "Sunset Chariot Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_296),
        WallpaperItem("guj_297", "શ્રી કૃષ્ણ મૂર્તિ", "Colorful Crown & Flute", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_297),
        WallpaperItem("guj_298", "રાધા કૃષ્ણ દર્શન", "Classic Vrindavan Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_298),
        WallpaperItem("guj_299", "શ્રી કૃષ્ણ વાંસળી • ચાંદ", "Golden Moon Dark Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_299),
        WallpaperItem("guj_300", "કાનુડો • કેનવાસ આર્ટ", "Blue & Yellow Painting", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_300),
        WallpaperItem("guj_301", "KRISHNA • સુદર્શન", "Dramatic Cloud Glow", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_301),
        WallpaperItem("guj_302", "श्री कृष्ण • મોરપંખ", "Minimal Black Artwork", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_302),
        WallpaperItem("guj_303", "શ્રી કૃષ્ણ કમળ", "Teal Watercolor Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_303),
        WallpaperItem("guj_304", "માખણચોર બાળ કૃષ્ણ", "Classic Makhan Pot", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_304),
        WallpaperItem("guj_305", "ચાંદની રાતે કૃષ્ણ", "Celestial Night Flute", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_305),
        WallpaperItem("guj_306", "શ્રી કૃષ્ણ સ્મિત • સ્કેચ", "Blue Glow Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_306),
        WallpaperItem("guj_307", "બાળ ગોપાલ વાંસળી", "Soft Watercolor Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_307),
        WallpaperItem("guj_308", "કુરુક્ષેત્ર શ્વેત રથ", "Blue Sky Epic Chariot", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_308),
        WallpaperItem("guj_309", "ફૂલોમાં શ્રી કૃષ્ણ", "Floral Doorway Flute", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_309),
        WallpaperItem("guj_310", "સંઘર્ષ • કૃષ્ણ વિચાર", "Chariot Wheel Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_310),
        WallpaperItem("guj_311", "શ્રી કૃષ્ણ નયન", "Emerald Leaf Close-Up", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_311),
        WallpaperItem("guj_312", "ભીષ્મ પ્રતિજ્ઞા • ચક્ર", "Mahabharat Battle Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_312),
        WallpaperItem("guj_313", "ગીતા સારથિ રથ", "Classic Yellow Chariot", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_313),
        WallpaperItem("guj_314", "મોરપંખ • નિયોન કૃષ્ણ", "Glowing Cosmic Black", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_314),
        WallpaperItem("guj_315", "શંખનાદ • અર્જુન કૃષ્ણ", "Classic Golden Painting", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_315),
        WallpaperItem("guj_316", "પૂનમ રાતે વાંસળી", "Moonlight Silhouette", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_316),
        WallpaperItem("guj_317", "દિવ્ય વિશ્વરૂપ દર્શન", "Multi-Faced Divine Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_317),
        WallpaperItem("guj_318", "શ્રી કૃષ્ણ • પૂર્ણ ચંદ્ર", "Moonlit Rose Petals", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_318),

        // --- Earlier Added Collection (40 Devayat Bodar, Shri Vishnu, Hanuman, Rama & Krishna Wallpapers) ---
        WallpaperItem("guj_253", "વીર દેવાયત બોદર", "Full Statue Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_253),
        WallpaperItem("guj_254", "દેવાયત બોદર બલિદાન", "Traditional Folk Painting", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_254),
        WallpaperItem("guj_255", "Devayat Bodar • Ahir", "Heritage Warrior Poster", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_255),
        WallpaperItem("guj_256", "દેવાયત બોદર પ્રતિમા", "Night Garland Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_256),
        WallpaperItem("guj_257", "વીર દેવાયત સ્મારક", "Bronze Monument Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_257),
        WallpaperItem("guj_258", "દેવાયત બોદર ભાટિયા", "Saffron Flag Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_258),
        WallpaperItem("guj_259", "વીર આહિર દેવાયત બોદર", "Heritage Gate Poster", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_259),
        WallpaperItem("guj_260", "દેવાયત બોદર તલવાર", "Royal Folk Painting", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_260),
        WallpaperItem("guj_261", "દેવાયત આપા બોદર", "Punyathithi Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_261),
        WallpaperItem("guj_262", "દેવાયત બોદર ગાથા", "Classic Heritage Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_262),
        WallpaperItem("guj_263", "આહિર દેવાયત બોદર", "Memorial Statue View", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_263),
        WallpaperItem("guj_264", "દેવાયત બોદર • રેડ", "Bold Tribute Poster", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_264),
        WallpaperItem("guj_265", "Devayat Bodar Sunset", "Dramatic Sky Statue", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_265),
        WallpaperItem("guj_266", "શ્રી નારાયણ વિષ્ણુ", "Four-Armed Divine Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_266),
        WallpaperItem("guj_267", "પંચમુખી હનુમાન", "Radiant Saffron Glow", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_267),
        WallpaperItem("guj_268", "વિરાટ વિશ્વરૂપ દર્શન", "Cosmic Chariot Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_268),
        WallpaperItem("guj_269", "અનંત વિષ્ણુ દર્શન", "Cosmic Universe Orbs", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_269),
        WallpaperItem("guj_270", "ભક્ત હનુમાનજી", "Golden Devotional Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_270),
        WallpaperItem("guj_271", "હનુમાનજી ગદા • ગોલ્ડ", "Neon Black Silhouette", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_271),
        WallpaperItem("guj_272", "શેષનાગ વિષ્ણુ", "Cosmic Blue Ocean", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_272),
        WallpaperItem("guj_273", "ધ્યાનમગ્ન હનુમાન", "Dark Moody Artwork", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_273),
        WallpaperItem("guj_274", "Shri Hanuman Warrior", "Stone & Gold Statue", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_274),
        WallpaperItem("guj_275", "શ્રી રામ ધનુષધારી", "Pastel Divine Painting", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_275),
        WallpaperItem("guj_276", "રાજા રામચંદ્ર", "Royal Throne Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_276),
        WallpaperItem("guj_277", "શ્રી રામ • ગોલ્ડન", "Glowing Dark Silhouette", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_277),
        WallpaperItem("guj_278", "जय श्री राम", "Golden Black Wallpaper", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_278),
        WallpaperItem("guj_279", "સુદર્શનધારી કૃષ્ણ", "Classic Divine Painting", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_279),
        WallpaperItem("guj_280", "વિશ્વરૂપ દર્શન", "Sacred Mahabharat Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_280),
        WallpaperItem("guj_281", "દિવ્ય કૃષ્ણ સાગર", "Cosmic Blue Eyes Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_281),
        WallpaperItem("guj_282", "શ્રી રામ અને હનુમાન", "Divine Blessing Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_282),
        WallpaperItem("guj_283", "કૃષ્ણ સુદર્શન રક્ષા", "Mahabharat Epic Scene", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_283),
        WallpaperItem("guj_284", "ગીતા ઉપદેશ • રથ", "Golden Chariot Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_284),
        WallpaperItem("guj_285", "સંકટમોચન હનુમાન", "Devotional Art Collage", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_285),
        WallpaperItem("guj_286", "હનુમાનજી આશીર્વાદ", "Red & Gold Temple Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_286),
        WallpaperItem("guj_287", "શ્રી રામ લલ્લા અયોધ્યા", "Framed Temple Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_287),
        WallpaperItem("guj_288", "શ્રી કૃષ્ણ • कृष्ण", "Classic Dark Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_288),
        WallpaperItem("guj_289", "વિશ્વરૂપ • બ્લેક & વ્હાઇટ", "Monochrome Gita Scene", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_289),
        WallpaperItem("guj_290", "ગીતા ઉપદેશ દર્શન", "Classic Painting Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_290),
        WallpaperItem("guj_291", "ચતુર્ભુજ વિષ્ણુ દર્શન", "Krishna & Arjun Vision", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_291),
        WallpaperItem("guj_292", "કુરુક્ષેત્ર મહારથ", "Epic Four-Horse Chariot", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_292),

        // --- Earlier Added Collection (36 Vachhraj Dada, Shri Krishna, Warriors & Abstract Wallpapers) ---
        WallpaperItem("guj_217", "Gothic Floral Skull", "Monochrome Ink Art", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_217),
        WallpaperItem("guj_218", "Liquid Prism Flow", "Vibrant Abstract Swirl", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_218),
        WallpaperItem("guj_219", "Green & Blue Court", "Minimal Geometry Lines", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_219),
        WallpaperItem("guj_220", "Sun & Pool Grid", "Clean Blue Minimal", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_220),
        WallpaperItem("guj_221", "Retro Tile Blocks", "3D Geometric Abstract", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_221),
        WallpaperItem("guj_222", "Glass & Lime Discs", "3D Minimal Render", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_222),
        WallpaperItem("guj_223", "જય વાછરા દાદા", "Traditional Folk Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_223),
        WallpaperItem("guj_224", "નોડા ડાંગર આહિર", "Brave Lion Duel Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_224),
        WallpaperItem("guj_225", "વાછરા દાદા • બ્લેક", "Dark Horse Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_225),
        WallpaperItem("guj_226", "જય શ્રી વાછરાદાદા", "Temple & Horse Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_226),
        WallpaperItem("guj_227", "Veer Vachhraj Dada", "Golden Halo Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_227),
        WallpaperItem("guj_228", "વાછરા દાદા દર્શન", "Village Heritage Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_228),
        WallpaperItem("guj_229", "આહિર નોડાઆપા ડાંગર", "Classic Warrior Sketch", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_229),
        WallpaperItem("guj_230", "શ્રી કૃષ્ણ અર્જુન", "Mahabharat Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_230),
        WallpaperItem("guj_231", "બાળ કૃષ્ણ મોરપંખ", "Classic Divine Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_231),
        WallpaperItem("guj_232", "શ્રી કૃષ્ણ સ્મિત", "Mahabharat Classic", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_232),
        WallpaperItem("guj_233", "શ્રી કૃષ્ણ મુગટ", "Royal Crown Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_233),
        WallpaperItem("guj_234", "શ્રી કૃષ્ણ વાંસળી", "Divine Flute Moment", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_234),
        WallpaperItem("guj_235", "દ્વારકાધીશ દર્શન", "Classic Krishna Still", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_235),
        WallpaperItem("guj_236", "શ્રી કૃષ્ણ તેજ", "Golden Crown Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_236),
        WallpaperItem("guj_237", "શ્રી કૃષ્ણ સુવર્ણ", "Serene Smile Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_237),
        WallpaperItem("guj_238", "શ્રી કૃષ્ણ સ્કેચ", "Pencil Portrait Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_238),
        WallpaperItem("guj_239", "શ્રી કૃષ્ણ • બ્લેક", "Dark Stage Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_239),
        WallpaperItem("guj_240", "સુદર્શન ચક્રધારી", "Glowing Divine Krishna", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_240),
        WallpaperItem("guj_241", "શ્રી કૃષ્ણ દિવ્ય", "Radiant Eyes Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_241),
        WallpaperItem("guj_242", "શ્રી કૃષ્ણ શાંત", "Graceful Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_242),
        WallpaperItem("guj_243", "શ્રી કૃષ્ણ હસમુખ", "Joyful Classic Smile", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_243),
        WallpaperItem("guj_244", "શ્રી કૃષ્ણ મુરલી", "Flute Under Trees", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_244),
        WallpaperItem("guj_245", "શ્રી કૃષ્ણ રાજસી", "Royal Smile Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_245),
        WallpaperItem("guj_246", "ગીતા ઉપદેશ", "Krishna & Arjun Chariot", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_246),
        WallpaperItem("guj_247", "શ્રી કૃષ્ણ કોલાજ", "Bhakti Moments Grid", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_247),
        WallpaperItem("guj_248", "મહાભારત રાજસી યોદ્ધા", "Classic Epic Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_248),
        WallpaperItem("guj_249", "વાસુદેવ શ્રી કૃષ્ણ", "Peacock Crown Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_249),
        WallpaperItem("guj_250", "શ્રી કૃષ્ણ નીલ આકાશ", "Sky Crown Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_250),
        WallpaperItem("guj_251", "શ્રી કૃષ્ણ દર્શન", "Dark Stage Classic", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_251),
        WallpaperItem("guj_252", "શ્રી કૃષ્ણ ક્લોઝઅપ", "Calm Gaze Portrait", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_252),

        // --- Previous Collection (11 Ahir, Yadav, Warrior & Krishna Wallpapers) ---
        WallpaperItem("guj_206", "AHIR સિંહ ચિહ્ન", "Red & Black Lion Logo", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_206),
        WallpaperItem("guj_207", "AHIR • તિલક", "Dark Grunge Emblem", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_207),
        WallpaperItem("guj_208", "YADAV JI", "Dark Hoodie Silhouette", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_208),
        WallpaperItem("guj_209", "જય યાદવ જય માધવ", "Ahir Regiment Emblem", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_209),
        WallpaperItem("guj_210", "AHIR • શૂરવીર", "Golden Crown & Warrior", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_210),
        WallpaperItem("guj_211", "યાદવ • શ્રી કૃષ્ણ", "Minimal Flute Line Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_211),
        WallpaperItem("guj_212", "આહિર • સુદર્શન ચક્ર", "Gold Swords Emblem", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_212),
        WallpaperItem("guj_213", "અહીર • મોરપંખ સિંહ", "Lion & Feather Dark Art", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_213),
        WallpaperItem("guj_214", "શ્રી કૃષ્ણ વાંસળી", "Cyan Neon Line Art", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_214),
        WallpaperItem("guj_215", "AHIR • સાવજ ગર્જના", "Red & White AMOLED Logo", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_215),
        WallpaperItem("guj_216", "આહિર • તલવાર કેલિગ્રાફી", "Minimal Dark Sword Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_216),

        // --- Previous Collection (53 Warriors, Mahadev, Ganesha, Heroes & Abstract Wallpapers) ---
        WallpaperItem("guj_153", "Iron Man Armor", "Neon Suit • Hero Art", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_153),
        WallpaperItem("guj_154", "Court Minimal", "Orange & Navy Geometry", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_154),
        WallpaperItem("guj_155", "Pastel Pillars", "Soft Minimal Art", WallpaperCategory.MINIMAL, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_155),
        WallpaperItem("guj_156", "Avengers Assemble", "Infinity Poster", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_156),
        WallpaperItem("guj_157", "Metallic Emblem A", "Dark Red Glow", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_157),
        WallpaperItem("guj_158", "Amethyst Prism", "3D Crystal Facets", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_158),
        WallpaperItem("guj_159", "Peach & Sage", "Soft Horizon Gradient", WallpaperCategory.GRADIENTS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_159),
        WallpaperItem("guj_160", "મહાદેવ જળરંગ", "Lord Shiva Watercolor", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_160),
        WallpaperItem("guj_161", "મહાદેવ • ચંદ્રધારી", "Dark AMOLED Shiva", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_161),
        WallpaperItem("guj_162", "મોરપંખ ઝાકળ", "Peacock Feather Macro", WallpaperCategory.NATURE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_162),
        WallpaperItem("guj_163", "શિવ ધૂમ્ર આર્ટ", "White Smoke Mahadev", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_163),
        WallpaperItem("guj_164", "ભોલેનાથ મૂર્તિ", "Trishul & Damru", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_164),
        WallpaperItem("guj_165", "આદિયોગી શિવ", "Golden Sky Statue", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_165),
        WallpaperItem("guj_166", "મહાદેવ પૂર્ણિમા", "Full Moon Trishul", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_166),
        WallpaperItem("guj_167", "શ્રી કૃષ્ણ નિયોન", "Glowing Dark Krishna", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_167),
        WallpaperItem("guj_168", "નીલકંઠ મહાદેવ", "Blue Shiva Sketch", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_168),
        WallpaperItem("guj_169", "SHIVA • ધ્યાનમગ્ન", "Black & White Poster", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_169),
        WallpaperItem("guj_170", "Hexagon Neon Grid", "Blue & Purple Dark", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_170),
        WallpaperItem("guj_171", "Speed Runner Blue", "Retro Pop Art", WallpaperCategory.ABSTRACT, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_171),
        WallpaperItem("guj_172", "ક્ષત્રિય • મૃગેન્દ્ર", "Golden Lion Emblem", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_172),
        WallpaperItem("guj_173", "મહારાણા પ્રતાપ", "Orange Art Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_173),
        WallpaperItem("guj_174", "ક્ષત્રિય ઢાલ-તલવાર", "Royal Crest Emblem", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_174),
        WallpaperItem("guj_175", "ક્ષત્રિય કેલિગ્રાફી", "Black & White Brush", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_175),
        WallpaperItem("guj_176", "Pratap The Legend", "Mewar Pride • 1540", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_176),
        WallpaperItem("guj_177", "મહારાણા પ્રતાપ સ્કેચ", "Minimal Line Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_177),
        WallpaperItem("guj_178", "વીર મહારાણા પ્રતાપ", "Classic Painting", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_178),
        WallpaperItem("guj_179", "સૂર્યવંશી મહારાણા", "Lion Sun & Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_179),
        WallpaperItem("guj_180", "હલ્દીઘાટી સ્મારક", "Maharana & Chetak", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_180),
        WallpaperItem("guj_181", "રાણા પ્રતાપ • ભાલો", "Full Royal Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_181),
        WallpaperItem("guj_182", "મહારાણા પ્રતાપ કવચ", "Dark Armor Painting", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_182),
        WallpaperItem("guj_183", "King of Mewar", "Maharana Pratap Dark", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_183),
        WallpaperItem("guj_184", "છત્રપતિ શિવાજી મહારાજ", "Equestrian Bronze Statue", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_184),
        WallpaperItem("guj_185", "શિવાજી મહારાજ આર્ટ", "Royal White Vector", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_185),
        WallpaperItem("guj_186", "છત્રપતિ • અશ્વારોહી", "Storm Clouds Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_186),
        WallpaperItem("guj_187", "શિવાજી મહારાજ પ્રતિમા", "Gold & Black Bust", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_187),
        WallpaperItem("guj_188", "શિવાજી મહારાજ સૂર્યોદય", "Bhagwa Flag & Horse", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_188),
        WallpaperItem("guj_189", "રાજે • સ્વરાજ્ય", "Orange Silhouette Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_189),
        WallpaperItem("guj_190", "શિવાજી મહારાજ સ્કેચ", "Pencil Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_190),
        WallpaperItem("guj_191", "છત્રપતિ તલવાર પ્રતિમા", "Sky View Statue", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_191),
        WallpaperItem("guj_192", "શિવાજી મહારાજ ઇંક આર્ટ", "Vintage Grunge Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_192),
        WallpaperItem("guj_193", "શિવાજી મહારાજ • તિલક", "Rich Color Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_193),
        WallpaperItem("guj_194", "શિવાજી મહારાજ સુવર્ણ", "Golden Pagdi Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_194),
        WallpaperItem("guj_195", "સ્વરાજ્ય સંસ્થાપક", "Sunset Canvas Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_195),
        WallpaperItem("guj_196", "શિવાજી મહારાજ લાલ આભા", "Crimson Glow Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_196),
        WallpaperItem("guj_197", "શિવાજી મહારાજ શિલ્પ", "Carved Wood Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_197),
        WallpaperItem("guj_198", "લાલબાગચા રાજા", "Ganpati Bappa Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_198),
        WallpaperItem("guj_199", "શ્રી ગણેશાય નમઃ", "Lord Ganesha & Modak", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_199),
        WallpaperItem("guj_200", "મહારાણા • રણભૂમિ", "Warrior & Horse Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_200),
        WallpaperItem("guj_201", "શિવાજી મહારાજ નિયોન", "Glowing Halo Art", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_201),
        WallpaperItem("guj_202", "રાયગઢ સિંહાસન", "Shivaji Maharaj Statue", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_202),
        WallpaperItem("guj_203", "શિવાજી મહારાજ • બ્લેક", "Dark Side Portrait", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_203),
        WallpaperItem("guj_204", "શિવાજી મહારાજ પાષાણ", "Monochrome Sculpture", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_204),
        WallpaperItem("guj_205", "રાજે • ગર્જના", "Dark Dhol Tribute", WallpaperCategory.WARRIORS, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_205),

        // --- Earlier Added Collection (40 Dwarkadhish, Gita, Dayro & Sahitya Wallpapers) ---
        WallpaperItem("guj_113", "જીવન એ સૌથી મોટી શાળા", "Gujarati Suvichar", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_113),
        WallpaperItem("guj_114", "કોઈનું ખરાબ એટલું જ કરો", "Life Quote • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_114),
        WallpaperItem("guj_115", "દરેક દિવસે કરેલી મહેનત", "Motivation • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_115),
        WallpaperItem("guj_116", "મિત્ર ની ખુબ જ સુંદર વ્યાખ્યા", "Krishna & Sudama", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_116),
        WallpaperItem("guj_117", "દ્વારકા નગરી", "Aerial Sea View", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_117),
        WallpaperItem("guj_118", "દ્વારકાધીશ મંદિર", "Sunset Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_118),
        WallpaperItem("guj_119", "શ્રી દ્વારકાધીશ", "Shringar Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_119),
        WallpaperItem("guj_120", "જય દ્વારકાધીશ ધ્વજા", "Dwarka Temple", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_120),
        WallpaperItem("guj_121", "હર સ્થિતિ મેં સ્થિર રહો", "Krishna & Arjun", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_121),
        WallpaperItem("guj_122", "કર્મ કરો પાર્થ", "Gita Art • Krishna", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_122),
        WallpaperItem("guj_123", "I Won't Let You Fail", "Krishna & Arjun", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_123),
        WallpaperItem("guj_124", "યદા યદા હિ ધર્મસ્ય", "Bhagavad Gita Frame", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_124),
        WallpaperItem("guj_125", "ભગવદ્ ગીતા ૬.૪", "Flute Krishna Shloka", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_125),
        WallpaperItem("guj_126", "સુખદુઃખે સમે કૃત્વા", "Gita Gold Mandala", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_126),
        WallpaperItem("guj_127", "સર્વધર્માન્પરિત્યજ્ય", "Gita Blue Mandala", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_127),
        WallpaperItem("guj_128", "યદા યદા હિ ધર્મસ્ય", "Gita Color Mandala", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_128),
        WallpaperItem("guj_129", "શ્રીમદ્ ભગવદ્ ગીતા", "Morpankh & Diya", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_129),
        WallpaperItem("guj_130", "અહં કૃત્સ્નસ્ય જગતઃ", "Gita Dark Mandala", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_130),
        WallpaperItem("guj_131", "યદા યદા હિ ધર્મસ્ય", "Mahabharat Collage", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_131),
        WallpaperItem("guj_132", "છંદ વીર રસ", "Kavi Shri Pingal", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_132),
        WallpaperItem("guj_133", "રાજભા ગઢવી", "Dayro • Red Turban", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_133),
        WallpaperItem("guj_134", "કટારી નું વર્ણન", "Sapakhru • Sahitya", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_134),
        WallpaperItem("guj_135", "આ કળિયુગ છે પાર્થ", "Krishna Sunset Quote", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_135),
        WallpaperItem("guj_136", "રાજભા ગઢવી • શાલ", "Lok Sahityakar", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_136),
        WallpaperItem("guj_137", "લાલ પાઘડી • રાજભા", "Dayro Portrait", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_137),
        WallpaperItem("guj_138", "લોકસાહિત્યકાર", "Rajbha Gadhvi", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_138),
        WallpaperItem("guj_139", "હાસ્ય ડાયરો", "Blue Kurta • Dayro", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_139),
        WallpaperItem("guj_140", "કાઠિયાવાડી પહેરવેશ", "Desi Poshak • Lathi", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_140),
        WallpaperItem("guj_141", "ડાયરાની મોજ", "Stage Mic • Dayro", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_141),
        WallpaperItem("guj_142", "શ્રી દ્વારકાધીશ • રાજભોગ", "Orange Shringar", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_142),
        WallpaperItem("guj_143", "પીળો કુર્તો • ડાયરો", "Rajbha Gadhvi Live", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_143),
        WallpaperItem("guj_144", "શ્રી દ્વારકાધીશ • લીલા વાઘા", "Royal Shringar", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_144),
        WallpaperItem("guj_145", "શ્રી કૃષ્ણ વાંસળી", "Flower Shringar", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_145),
        WallpaperItem("guj_146", "બાલકૃષ્ણ બાંસુરી", "Vrindavan Darshan", WallpaperCategory.BHAKTI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_146),
        WallpaperItem("guj_147", "ડહાપણ શીખવે દુહો", "Gadhvi Haribha Madhuda", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_147),
        WallpaperItem("guj_148", "ચારણી સાહિત્ય", "Duha • Quill Ink", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_148),
        WallpaperItem("guj_149", "સાંધા તોડ્યા પાંજરાવાળા", "Charani Sahitya", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_149),
        WallpaperItem("guj_150", "વીર વાછરાડા", "Solanki Duha", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_150),
        WallpaperItem("guj_151", "દુહો દસમો વેદ", "Charani Heritage", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_151),
        WallpaperItem("guj_152", "સાવજડા ભણાઈ સોઈ", "Darbar Sketch • Quote", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_152),

        // --- Earlier Added Collection (32 Unique Photos & Wallpapers) ---
        WallpaperItem("guj_81", "એકલો જ વાર્તા બદલીને રાખી દે", "Attitude Quote • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_81),
        WallpaperItem("guj_82", "અરે આ દુનિયા પણ અજીબ છે", "Attitude Quote • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_82),
        WallpaperItem("guj_83", "સમય નું ચક્ર જ્યારે ફરે", "Samay Quote • Gujarati", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_83),
        WallpaperItem("guj_84", "શાંત રહેવાથી સાવજની જાત ના બદલાય", "Lion Couple • Sunset", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_84),
        WallpaperItem("guj_85", "આપણું status જોઈને કોઈ", "Royal Queen • B&W", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_85),
        WallpaperItem("guj_86", "મર્યાદા નામની વસ્તુ નડે છે", "Royal Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_86),
        WallpaperItem("guj_87", "હથેળી ની રેખા માં નસીબ", "Ocean Waves • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_87),
        WallpaperItem("guj_88", "સિંહને રાજા બનાવવા રાજ્યાભિષેક", "Lion Suvichar • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_88),
        WallpaperItem("guj_89", "વક્ત કા ખાસ હોના જરૂરી નહીં", "Attitude Shayari", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_89),
        WallpaperItem("guj_90", "મજબૂત થવાની મજા ત્યારે જ", "Eagle Quote • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_90),
        WallpaperItem("guj_91", "શાંત સમજીને ઓલવવાની કોશિશ", "Leopard Attitude", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_91),
        WallpaperItem("guj_92", "બાકર બચ્ચા લાખ, સિંહણ બચ્ચું એક", "Lion & Cub • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_92),
        WallpaperItem("guj_93", "સ્વમાનની વાતમાં સમાધાન ના હોય", "Krishna Silhouette", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_93),
        WallpaperItem("guj_94", "અમે બદલાતા નથી સમય પ્રમાણે", "Black Shirt Attitude", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_94),
        WallpaperItem("guj_95", "તમારો ગુનો ના હોય ને જો કોઈ", "Devayat Khavad • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_95),
        WallpaperItem("guj_96", "બોલવાનું તો બધા જાણે છે", "Lion Wisdom • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_96),
        WallpaperItem("guj_97", "અમારું મૌન ખાલી નથી", "Jeep Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_97),
        WallpaperItem("guj_98", "વટે ચડવામાં ને વેર લેવામાં", "Savaj Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_98),
        WallpaperItem("guj_99", "સ્વાભિમાન સાથે સમાધાન ક્યારેય નહીં", "Chhatrapati Shivaji Sketch", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_99),
        WallpaperItem("guj_100", "સાવજના સપના જોવા માટે સિંહણ", "Bike Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_100),
        WallpaperItem("guj_101", "ચાહવા વાળા ઓછા હશે તો ચાલશે", "Lion Quote • B&W", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_101),
        WallpaperItem("guj_102", "માચિસ તો યૂં હી બદનામ હૈ", "Attitude Shayari", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_102),
        WallpaperItem("guj_103", "ચાર દિવસ બાજ ના ઉડે તો", "Eagle Sky • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_103),
        WallpaperItem("guj_104", "જો બધા મારી વિરુદ્ધ છે", "B&W Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_104),
        WallpaperItem("guj_105", "સિંહ જેવું કલેજું હોય ને તો", "Night Road Quote", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_105),
        WallpaperItem("guj_106", "પોતાની ઔકાત હશે તો દુનિયા", "Red Turban • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_106),
        WallpaperItem("guj_107", "મુખે મોતીડાં ઝરે, હૈયે હંસલા", "Golden Lion Poster", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_107),
        WallpaperItem("guj_108", "બીજાના સહારે તરવા વાળા", "Sketch Quote • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_108),
        WallpaperItem("guj_109", "આમતો ગુંડો બનવાનો શોખ હતો", "Sunset Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_109),
        WallpaperItem("guj_110", "પ્રતિભા ભગવાન આપે છે", "Gujarati Suvichar Note", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_110),
        WallpaperItem("guj_111", "સ્વમાનની વાતમાં સમાધાન ના હોય", "Krishna Sunset • Edition", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_111),
        WallpaperItem("guj_112", "કોઈ દિવસ સમસ્યા ના આવે", "Swami Vivekananda", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_112),

        // --- Earlier Added Collection (40 Photos & Wallpapers) ---
        WallpaperItem("guj_41", "ગલતિયાં ભી હોગી", "Eagle Attitude • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_41),
        WallpaperItem("guj_42", "જંગલની અર્થવ્યવસ્થા", "Tiger Attitude • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_42),
        WallpaperItem("guj_43", "જીવનને સમજવું હોય તો", "Eagle Suvichar", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_43),
        WallpaperItem("guj_44", "ઇંતજાર કર મૌકે કા", "Eagle Focus • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_44),
        WallpaperItem("guj_45", "જેનું નામ બાજ હોય", "Eagle Flight • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_45),
        WallpaperItem("guj_46", "સંભલને કા મૌકા", "Eagle Eyes • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_46),
        WallpaperItem("guj_47", "ધ્યાન તો અમારું બધી જગ્યાએ", "Blue Eagle • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_47),
        WallpaperItem("guj_48", "કબૂતર પકડે જાતે હૈ બાજ નહીં", "Eagle Strike • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_48),
        WallpaperItem("guj_49", "લૂંટ લેતે હૈં અપને હી", "Eagle Portrait • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_49),
        WallpaperItem("guj_50", "બદલા લેંગે હર અપમાન કા", "Dark Eagle • Fire Eye", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_50),
        WallpaperItem("guj_51", "બાજ હંમેશા એકલું જ ઊડે", "Eagle Confidence", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_51),
        WallpaperItem("guj_52", "રમેશ મેહતા કૉમેડી", "Gujarati Comedy", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_52),
        WallpaperItem("guj_53", "બીજાનું પાણી ત્યારે જ માપવું", "Eagle Wisdom • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_53),
        WallpaperItem("guj_54", "વીર હમીરજી ગોહિલ", "Somnath Pride", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_54),
        WallpaperItem("guj_55", "અડગ રહેવું, અચળ રહેવું", "Eagle Quote • Gujarati", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_55),
        WallpaperItem("guj_56", "Veer Hamirji Gohil", "Sunset Statue", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_56),
        WallpaperItem("guj_57", "ઉઠે અલબેલા, ચડે અકેલા", "Kathiyawadi Khameer", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_57),
        WallpaperItem("guj_58", "ગિર નો સાવજ", "Golden Savaj Walk", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_58),
        WallpaperItem("guj_59", "મુઝે હદ મેં રહના પસંદ હૈ", "Black Eagle • Hindi", WallpaperCategory.EAGLE, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_59),
        WallpaperItem("guj_60", "ગામડું કેવું હોય?", "Gujarati Kavita", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_60),
        WallpaperItem("guj_61", "વનરાજ", "Gir Forest Lion", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_61),
        WallpaperItem("guj_62", "સાવજ ની ગર્જના", "Roaring Lion", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_62),
        WallpaperItem("guj_63", "સંધ્યાનો સાવજ", "Sunset Lion", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_63),
        WallpaperItem("guj_64", "કેસરી", "Golden Mane Lion", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_64),
        WallpaperItem("guj_65", "શિકારી તો હમસે ભી બડે હૈં", "Tiger Attitude • Hindi", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_65),
        WallpaperItem("guj_66", "જંગલનો રાજા", "Royal Lion Walk", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_66),
        WallpaperItem("guj_67", "બધાની Choice Branded ના હોય", "Car Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_67),
        WallpaperItem("guj_68", "તેરે કાબિલ નહીં હૈ હમ", "Attitude Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_68),
        WallpaperItem("guj_69", "સ્વભાવમાં નમ્રતા છે અહંકાર નહીં", "Gujarati Attitude", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_69),
        WallpaperItem("guj_70", "એકલો જોઈને હાથ ના અડાડી દેતો", "Sunset Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_70),
        WallpaperItem("guj_71", "અમને વફાદારીનો નશો છે", "Dosti Quote • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_71),
        WallpaperItem("guj_72", "ફાવે તો બોલવાનું વાલા", "Short Attitude • Gujarati", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_72),
        WallpaperItem("guj_73", "શબ્દો કરતાં સબંધો વ્હાલા છે", "Lion Quote • B&W", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_73),
        WallpaperItem("guj_74", "તપવું ખરું પણ ઉકળવું નહિ", "Gujarati Suvichar", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_74),
        WallpaperItem("guj_75", "મોજમાં રેવું બધા સામે જોશમાં", "White Tiger • B&W", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_75),
        WallpaperItem("guj_76", "અંધારામાં ચમકતો સાવજ", "Dark Lion • Amber Eye", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_76),
        WallpaperItem("guj_77", "સવારમાં દબદબો સિંહનો જ હોય", "Lion Quote • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_77),
        WallpaperItem("guj_78", "હૈસિયત તો ઇતની હૈ", "Attitude Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_78),
        WallpaperItem("guj_79", "ભીડ મેં ખડા હોના મકસદ નહીં", "Motivation Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_79),
        WallpaperItem("guj_80", "મને ગુસ્સો આવે ત્યારે", "Savaj Attitude • Gujarati", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_80),

        // --- User Added Gujarati Collection (First 40 Photos & Wallpapers) ---
        WallpaperItem("guj_01", "લોનું લીધેલા કારખાના", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_01),
        WallpaperItem("guj_02", "ઈ થાતા હોય ન્યા થાય", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_02),
        WallpaperItem("guj_03", "લાગશે વાર પણ આવશે મજા", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_03),
        WallpaperItem("guj_04", "એકચ્યુલી હવે ઝઘડો ના કરાય", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_04),
        WallpaperItem("guj_05", "અહિયાં જાતું કરવાનું છે જ નહિ", "Devayat Khavad • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_05),
        WallpaperItem("guj_06", "બાજુમાં બેસવા વાળા ખદડા", "Dayro Status • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_06),
        WallpaperItem("guj_07", "ઘણા મને સલાહ આપે છે", "Attitude Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_07),
        WallpaperItem("guj_08", "ઈ નઈ તો બીજી કોયલ", "Devayat Khavad • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_08),
        WallpaperItem("guj_09", "રાણો રાણાની રીતે છે યાર", "Devayat Khavad • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_09),
        WallpaperItem("guj_10", "સીબરીયું ના કોઠે મરદ", "Lok Dayro", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_10),
        WallpaperItem("guj_11", "I Am Waiting For You", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_11),
        WallpaperItem("guj_12", "હમ ભી કિસી સે કમ નહીં", "Dayro Ni Moj", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_12),
        WallpaperItem("guj_13", "તમારી ગેરહાજરી એવી હોવી", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_13),
        WallpaperItem("guj_14", "સલાહ ખદડાઓ", "Dayro Status • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_14),
        WallpaperItem("guj_15", "પાછળથી જ ઘા કરવો પડે", "Gujarati Quote", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_15),
        WallpaperItem("guj_16", "મિત્ર એટલે છેલ્લો સિક્કો", "Kathiyawadi Quote", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_16),
        WallpaperItem("guj_17", "તકલીફ તો આવવા દો સાહેબ", "Devayat Khavad", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_17),
        WallpaperItem("guj_18", "કુતરા બહા કરે", "Gir No Sinh • B&W", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_18),
        WallpaperItem("guj_19", "તાપણા અને આપણા", "Kathiyawadi Suvichar", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_19),
        WallpaperItem("guj_20", "ચકલાં કોઈ દિવસ બાજ ન બને", "Devayat Khavad Poster", WallpaperCategory.DAYRO, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_20),
        WallpaperItem("guj_21", "સમયથી હારીને ઉભો હતો", "Gujarati Attitude", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_21),
        WallpaperItem("guj_22", "ખોરડું ભલે હોય ખાલી", "Kathiyawadi Khameer", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_22),
        WallpaperItem("guj_23", "હરામ નો રોટલો", "Kathiyawadi Quote", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_23),
        WallpaperItem("guj_24", "ભૂલ કાઢે એજ ભાઈબંધ", "Kathiyawadi Dosti", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_24),
        WallpaperItem("guj_25", "જીવાઈ ચુકેલી ક્ષણ", "Gujarati Suvichar", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_25),
        WallpaperItem("guj_26", "માણસને શરૂઆતમાં બધા સારા", "Gujarati Bhopo", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_26),
        WallpaperItem("guj_27", "કપડાં અને ચહેરો", "Kathiyawadi Reality", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_27),
        WallpaperItem("guj_28", "સબંધો નું માન રાખું છું", "Savaj No Dayro", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_28),
        WallpaperItem("guj_29", "અકેલે રહને મેં મત ડરના", "Eagle Attitude", WallpaperCategory.QUOTES, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_29),
        WallpaperItem("guj_30", "સિંહણ બચ્ચું એક હજારાં", "Savaj & Cub", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_30),
        WallpaperItem("guj_31", "હું સમજતો રહ્યો", "Kathiyawadi Thought", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_31),
        WallpaperItem("guj_32", "વધારે નથી બોલતો હું", "Lion Attitude", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_32),
        WallpaperItem("guj_33", "વકર જેદી કેહર બચ્ચા", "Gir Lion • Quote", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_33),
        WallpaperItem("guj_34", "કટારી નું કીર્તન", "Gujarati Sahitya", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_34),
        WallpaperItem("guj_35", "ઘોડેસવાર વીર", "Kathiyawadi Sketch", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_35),
        WallpaperItem("guj_36", "કાઠિયાવાડી દરબાર", "Heritage Sketch", WallpaperCategory.KATHIYAWADI, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_36),
        WallpaperItem("guj_37", "ડાલામથ્થો ને દશહથ્થો", "Gir Lion Duo", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_37),
        WallpaperItem("guj_38", "ગુસ્સો આવે ત્યારે થોભી જવું", "Night Lion Quote", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_38),
        WallpaperItem("guj_39", "સિંહ ના શિકારમાં શિકારી", "Lion Close-up", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_39),
        WallpaperItem("guj_40", "પોતાના દમ પર જીવતા", "Lion • B&W", WallpaperCategory.LION, WallpaperSourceType.DRAWABLE, drawableRes = R.drawable.img_guj_40),

        // --- Curated Scenic & Abstract Collection ---
        WallpaperItem(
            id = "curated_aurora",
            title = "Nordic Aurora",
            subtitle = "Emerald lights & alpine peaks",
            category = WallpaperCategory.NATURE,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableRes = R.drawable.img_wall_aurora
        ),
        WallpaperItem(
            id = "curated_dunes",
            title = "Twilight Dunes",
            subtitle = "Sculptural terracotta sands",
            category = WallpaperCategory.NATURE,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableRes = R.drawable.img_wall_dunes
        ),
        WallpaperItem(
            id = "curated_botanical",
            title = "Obsidian Flora",
            subtitle = "Dew-kissed emerald leaves",
            category = WallpaperCategory.CURATED,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableRes = R.drawable.img_wall_botanical
        ),
        WallpaperItem(
            id = "curated_abstract",
            title = "Liquid Glass",
            subtitle = "Coral & cyan silk ribbons",
            category = WallpaperCategory.ABSTRACT,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableRes = R.drawable.img_wall_abstract
        ),
        WallpaperItem(
            id = "proc_coral_silk",
            title = "Coral Wave",
            subtitle = "Warm silk vector mesh",
            category = WallpaperCategory.GRADIENTS,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.CORAL_SILK
        ),
        WallpaperItem(
            id = "proc_aurora_mesh",
            title = "Midnight Mesh",
            subtitle = "Soft emerald & violet glow",
            category = WallpaperCategory.GRADIENTS,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.AURORA_MESH
        ),
        WallpaperItem(
            id = "proc_topo_gold",
            title = "Gold Contours",
            subtitle = "Topographic dark lines",
            category = WallpaperCategory.MINIMAL,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.TOPOGRAPHIC_GOLD
        ),
        WallpaperItem(
            id = "proc_sunset_arch",
            title = "Terracotta Arch",
            subtitle = "Minimal sun geometry",
            category = WallpaperCategory.MINIMAL,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.SUNSET_ARCH
        ),
        WallpaperItem(
            id = "proc_ocean_horizon",
            title = "Deep Tide",
            subtitle = "Teal & mint gradient",
            category = WallpaperCategory.GRADIENTS,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.OCEAN_HORIZON
        ),
        WallpaperItem(
            id = "proc_cosmic_dust",
            title = "Nebula Drift",
            subtitle = "Starlight obsidian field",
            category = WallpaperCategory.ABSTRACT,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.COSMIC_DUST
        ),
        WallpaperItem(
            id = "proc_grid_retro",
            title = "Vapor Horizon",
            subtitle = "Synthwave perspective grid",
            category = WallpaperCategory.ABSTRACT,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.GRID_RETRO
        ),
        WallpaperItem(
            id = "proc_pastel_cloud",
            title = "Alabaster Mist",
            subtitle = "Soft pastel cloud bloom",
            category = WallpaperCategory.MINIMAL,
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralStyle = ProceduralStyle.PASTEL_CLOUD
        )
    )

    val allWallpapers: Flow<List<WallpaperItem>> = combine(
        dao.observeSavedWallpapers(),
        dao.observeFavorites()
    ) { savedEntities, favoriteEntities ->
        val favIds = favoriteEntities.map { it.wallpaperId }.toSet()
        val userItems = savedEntities.map { entity ->
            WallpaperItem(
                id = entity.id,
                title = entity.title,
                subtitle = entity.subtitle,
                category = WallpaperCategory.CURATED,
                sourceType = WallpaperSourceType.LOCAL_FILE,
                localFilePath = entity.filePath,
                isUserCreated = true,
                isCustomStudio = entity.isCustomStudio,
                isFavorite = entity.id in favIds,
                createdAt = entity.createdAt
            )
        }
        val curatedWithFav = curatedCatalog.map { item ->
            item.copy(isFavorite = item.id in favIds)
        }
        userItems + curatedWithFav
    }

    suspend fun importGalleryPhoto(uri: Uri, label: String? = null): Result<WallpaperItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = "gallery_${UUID.randomUUID()}"
                val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
                val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                val ext = when {
                    mimeType.contains("png") -> "png"
                    mimeType.contains("webp") -> "webp"
                    mimeType.contains("heic") -> "heic"
                    mimeType.contains("heif") -> "heif"
                    else -> "jpg"
                }
                val destFile = File(dir, "$id.$ext")
                val copied = WallpaperEngine.copyUriToLocalFileLossless(context, uri, destFile)
                if (!copied) error("Could not read selected photo")

                val now = System.currentTimeMillis()
                val title = label?.takeIf { it.isNotBlank() } ?: "Gallery Photo"
                val entity = SavedWallpaperEntity(
                    id = id,
                    title = title,
                    subtitle = "Original Quality",
                    filePath = destFile.absolutePath,
                    isCustomStudio = false,
                    createdAt = now
                )
                dao.insertSavedWallpaper(entity)
                WallpaperItem(
                    id = id,
                    title = title,
                    subtitle = entity.subtitle,
                    category = WallpaperCategory.CURATED,
                    sourceType = WallpaperSourceType.LOCAL_FILE,
                    localFilePath = destFile.absolutePath,
                    isUserCreated = true,
                    isCustomStudio = false,
                    createdAt = now
                )
            }
        }

    suspend fun createStudioWallpaper(config: StudioConfig): Result<WallpaperItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = "studio_${UUID.randomUUID()}"
                val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
                val destFile = File(dir, "$id.png")
                val display = WallpaperEngine.getRealDisplaySize(context)
                val bitmap = ProceduralWallpaperRenderer.renderStudio(
                    context = context,
                    config = config,
                    width = display.width.coerceAtLeast(1080),
                    height = display.height.coerceAtLeast(2400)
                )
                FileOutputStream(destFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val now = System.currentTimeMillis()
                val title = config.quoteText.trim().take(24).ifEmpty {
                    when (config.mode) {
                        StudioMode.GRADIENT -> "Custom Gradient"
                        StudioMode.PATTERN -> "Custom Pattern"
                        StudioMode.SOLID -> "Solid Canvas"
                    }
                }
                val entity = SavedWallpaperEntity(
                    id = id,
                    title = title,
                    subtitle = "Crafted in Offline Studio",
                    filePath = destFile.absolutePath,
                    isCustomStudio = true,
                    createdAt = now
                )
                dao.insertSavedWallpaper(entity)
                WallpaperItem(
                    id = id,
                    title = title,
                    subtitle = entity.subtitle,
                    category = WallpaperCategory.GRADIENTS,
                    sourceType = WallpaperSourceType.LOCAL_FILE,
                    localFilePath = destFile.absolutePath,
                    isUserCreated = true,
                    isCustomStudio = true,
                    createdAt = now
                )
            }
        }

    suspend fun toggleFavorite(wallpaperId: String) {
        if (dao.isFavorite(wallpaperId)) {
            dao.removeFavorite(wallpaperId)
        } else {
            dao.addFavorite(FavoriteWallpaperEntity(wallpaperId, System.currentTimeMillis()))
        }
    }

    suspend fun deleteLocalWallpaper(item: WallpaperItem) = withContext(Dispatchers.IO) {
        if (item.isUserCreated) {
            dao.deleteSavedWallpaper(item.id)
            dao.removeFavorite(item.id)
            item.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
    }
}
