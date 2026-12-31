package com.example.data

object StoreCatalogSeed {
    val categories: List<StoreCategory> = listOf(
        StoreCategory("deals", "Best Deals", "🔥", 0xFFFFD6D6),
        StoreCategory("fruit", "Fruits & Veg", "🥬", 0xFFDCF3C8),
        StoreCategory("cereal", "Teff & Cereals", "🌾", 0xFFFFE6C2),
        StoreCategory("spice", "Spices & Berbere", "🌶️", 0xFFFFDCB8),
        StoreCategory("coffee", "Coffee & Honey", "☕", 0xFFF6D9CD),
        StoreCategory("trad", "Traditional", "👗", 0xFFFDEEC9),
        StoreCategory("elec", "Electronics", "📱", 0xFFD5E3FF),
        StoreCategory("fashion", "Fashion & Beauty", "👜", 0xFFE3DEFD),
        StoreCategory("home", "Home & Kitchen", "🍲", 0xFFDEDCF7),
        StoreCategory("books", "Books & Courses", "📚", 0xFFCFE2FF),
        StoreCategory("craft", "Handicrafts", "🧺", 0xFFD9DCFF),
        StoreCategory("gift", "Gifts & More", "🎁", 0xFFF5DDFF),
    )

    val defaultProducts: List<StoreProduct> = listOf(
        // Best Deals
        StoreProduct("teff", "Teff Flour 1kg", "የጤፍ ዱቄት", "deals", 90.0, 110.0, 1.0, 60L, "sack", "Fresh stone-milled Ethiopian teff flour ideal for soft injera."),
        StoreProduct("honey", "Natural Honey 500g", "ማር", "deals", 280.0, 330.0, 0.6, 35L, "jar", "Pure highland floral honey harvested in Gojjam."),
        StoreProduct("shoes", "Sport Shoes", "ጫማ", "deals", 1200.0, 1460.0, 0.8, 22L, "shoe", "Lightweight athletic running shoes built for city streets."),
        // Fruits & Veg
        StoreProduct("orange", "Oranges 1kg", "ብርቱካን", "fruit", 120.0, 0.0, 1.0, 45L, "fruit", "Sweet juicy oranges sourced from Upper Awash orchards."),
        StoreProduct("banana", "Bananas", "ሙዝ", "fruit", 60.0, 0.0, 0.7, 50L, "bananas", "Naturally ripened Arba Minch highland bananas."),
        StoreProduct("tomato", "Tomatoes 1kg", "ቲማቲም", "fruit", 70.0, 0.0, 1.0, 55L, "veg", "Firm vine-ripened red tomatoes for doro wot and salads."),
        StoreProduct("onion", "Red Onions 1kg", "ሽንኩርት", "fruit", 65.0, 0.0, 1.0, 80L, "veg", "Aromatic Ziway red onions essential for Ethiopian cooking."),
        // Teff & Cereals
        StoreProduct("teff5", "White Teff 5kg", "ነጭ ጤፍ", "cereal", 430.0, 0.0, 5.0, 30L, "sack", "Premium Magna white teff 5kg family sack."),
        StoreProduct("barley", "Barley 1kg", "ገብስ", "cereal", 85.0, 0.0, 1.0, 45L, "sack", "Whole grain roasted barley ready for kolo or besso."),
        StoreProduct("lentil", "Lentils 1kg", "ምስር", "cereal", 160.0, 0.0, 1.0, 40L, "sack", "Cleaned split red lentils for rich misir wot."),
        // Spices & Berbere
        StoreProduct("berbere", "Berbere 500g", "በርበሬ", "spice", 260.0, 0.0, 0.5, 50L, "basket", "Traditional sun-dried chili blend with korarima and fenugreek."),
        StoreProduct("shiro", "Shiro 1kg", "ሽሮ", "spice", 210.0, 0.0, 1.0, 45L, "sack", "Spiced roasted chickpea flour for comforting shiro wot."),
        StoreProduct("mitmita", "Mitmita 250g", "ሚጥሚጣ", "spice", 150.0, 0.0, 0.25, 40L, "basket", "Fiery bird's-eye chili spice blend for kitfo and tibs."),
        // Coffee & Honey
        StoreProduct("coffee", "Coffee Beans 500g", "ቡና", "coffee", 320.0, 0.0, 0.5, 65L, "pack", "Single-origin Yirgacheffe whole roasted coffee beans."),
        StoreProduct("jebena", "Jebena Coffee Pot", "ጀበና", "coffee", 380.0, 0.0, 1.2, 18L, "jebena", "Handcrafted black clay traditional Ethiopian coffee pot."),
        StoreProduct("honey1", "White Honey 1kg", "ነጭ ማር", "coffee", 520.0, 0.0, 1.1, 25L, "jar", "Rare Tigray highland raw white honey."),
        // Traditional
        StoreProduct("kemis", "Habesha Kemis", "ሐበሻ ቀሚስ", "trad", 750.0, 1000.0, 0.7, 15L, "kemis", "Handwoven cotton dress with golden tibeb embroidery."),
        StoreProduct("kemis2", "Kemis, Red Tibeb", "ቀይ ጥበብ", "trad", 980.0, 0.0, 0.7, 12L, "kemis", "Elegant holiday Habesha kemis featuring crimson tibeb border."),
        StoreProduct("netela", "Netela Shawl", "ነጠላ", "trad", 450.0, 0.0, 0.3, 30L, "netela", "Breathable hand-loomed cotton shawl with blue trim."),
        // Electronics
        StoreProduct("phone", "Smartphone", "ስልክ", "elec", 11500.0, 0.0, 0.2, 10L, "phone", "Dual-SIM 4G Android smartphone with 5000mAh battery."),
        StoreProduct("head", "Headphones", "የጆሮ ማዳመጫ", "elec", 1850.0, 0.0, 0.3, 24L, "headphones", "Wireless over-ear headphones with crisp bass."),
        StoreProduct("phone2", "Power Bank", "ፓወር ባንክ", "elec", 1400.0, 0.0, 0.4, 30L, "pack", "Fast-charging 20,000mAh portable power bank."),
        // Fashion & Beauty
        StoreProduct("bag", "Handbag", "ቦርሳ", "fashion", 1350.0, 0.0, 0.6, 20L, "bag", "Structured leather-style everyday shoulder handbag."),
        StoreProduct("sneak", "White Sneakers", "ነጭ ጫማ", "fashion", 980.0, 1200.0, 0.8, 28L, "shoe", "Classic clean white low-top sneakers."),
        StoreProduct("oil", "Hair Butter", "የፀጉር ቅቤ", "fashion", 190.0, 0.0, 0.3, 42L, "jar", "Organic nourishing herbal hair butter."),
        // Home & Kitchen
        StoreProduct("pot", "Cooking Pot", "ድስት", "home", 690.0, 0.0, 1.5, 20L, "pot", "Heavy-gauge stainless steel family stew pot."),
        StoreProduct("pan", "Small Saucepan", "ትንሽ ድስት", "home", 420.0, 0.0, 0.9, 25L, "pot", "Compact saucepan for tea, milk, and quick sauces."),
        StoreProduct("mitad", "Clay Dist", "የሸክላ ድስት", "home", 350.0, 0.0, 1.8, 16L, "jebena", "Traditional earthen clay pot for slow-simmered wot."),
        // Books & Courses
        StoreProduct("b1", "Amharic Reader", "አማርኛ", "books", 240.0, 0.0, 0.4, 35L, "book", "Illustrated Amharic reading guide for all ages."),
        StoreProduct("b2", "Coding Course", "ኮርስ", "books", 900.0, 0.0, 0.2, 40L, "book", "Hands-on mobile and web programming workbook."),
        StoreProduct("b3", "Ethiopian Cooking", "ምግብ", "books", 380.0, 0.0, 0.5, 28L, "book", "60 classic regional recipes from across Ethiopia."),
        // Handicrafts
        StoreProduct("mesob", "Mesob Basket", "መሶብ", "craft", 850.0, 0.0, 1.3, 14L, "mesob", "Handwoven colorful traditional dining basket with lid."),
        StoreProduct("sefed", "Woven Tray", "ሰፌድ", "craft", 300.0, 0.0, 0.4, 30L, "basket", "Tightly braided flat serving and winnowing tray."),
        StoreProduct("jeb2", "Decor Jebena", "ጌጥ ጀበና", "craft", 460.0, 0.0, 1.0, 18L, "jebena", "Ceremonial painted jebena centerpiece."),
        // Gifts & More
        StoreProduct("gift1", "Gift Box", "ስጦታ", "gift", 350.0, 0.0, 0.6, 40L, "gift", "Wrapped celebration gift box ready to personalize."),
        StoreProduct("gift2", "Holiday Box", "የበዓል ስጦታ", "gift", 520.0, 0.0, 0.9, 25L, "gift", "Enkutatash & Genna festive hamper box."),
        StoreProduct("gift3", "Coffee Gift Set", "የቡና ስጦታ", "gift", 780.0, 0.0, 1.4, 20L, "gift", "Artisanal coffee beans paired with roasted spice treats."),
    )

    fun categoryById(id: String): StoreCategory =
        categories.firstOrNull { it.id == id } ?: categories.first()

    fun productEmoji(modelType: String, categoryId: String): String = when (modelType) {
        "sack" -> "🌾"
        "jar" -> "🍯"
        "shoe" -> "👟"
        "fruit" -> "🍊"
        "bananas" -> "🍌"
        "veg" -> "🍅"
        "basket" -> "🌶️"
        "pack" -> if (categoryId == "elec") "🔋" else "☕"
        "jebena" -> "🫖"
        "kemis" -> "👗"
        "netela" -> "🧣"
        "phone" -> "📱"
        "headphones" -> "🎧"
        "bag" -> "👜"
        "pot" -> "🍲"
        "book" -> "📚"
        "mesob" -> "🧺"
        "gift" -> "🎁"
        else -> categoryById(categoryId).emoji
    }
}
