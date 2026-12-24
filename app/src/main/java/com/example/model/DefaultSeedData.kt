package com.example.model

data class SeedGroupDef(
    val id: String,
    val kind: String,
    val name: String,
    val nameHi: String,
    val nameUr: String,
    val iconKey: String,
    val colorHex: String,
    val categories: List<SeedCategoryDef>,
)

data class SeedCategoryDef(
    val id: String,
    val name: String,
    val nameHi: String,
    val nameUr: String,
    val iconKey: String = "label",
)

data class SeedSavingsGoalDef(
    val id: String,
    val name: String,
    val defaultTarget: Double,
    val colorHex: String,
)

object DefaultSeedData {

    val expenseGroups: List<SeedGroupDef> = listOf(
        SeedGroupDef(
            id = "grp_home", kind = "EXPENSE",
            name = "Home Expenses", nameHi = "घर का खर्च", nameUr = "گھر کے اخراجات",
            iconKey = "home", colorHex = "#0A6B4C",
            categories = listOf(
                SeedCategoryDef("cat_home_grocery", "Grocery", "किराना / राशन", "راشن / گروسری", "shopping_cart"),
                SeedCategoryDef("cat_home_veg", "Vegetables", "सब्जियाँ", "سبزیاں", "eco"),
                SeedCategoryDef("cat_home_fruits", "Fruits", "फल", "پھل", "eco"),
                SeedCategoryDef("cat_home_milk", "Milk", "दूध", "دودھ", "local_drink"),
                SeedCategoryDef("cat_home_electricity", "Electricity", "बिजली बिल", "بجلی کا بل", "bolt"),
                SeedCategoryDef("cat_home_gas", "Gas", "गैस सिलेंडर", "گیس", "local_fire_department"),
                SeedCategoryDef("cat_home_water", "Water", "पानी बिल", "پانی کا بل", "water_drop"),
                SeedCategoryDef("cat_home_rent", "House Rent", "मकान किराया", "مکان کا کرایہ", "home"),
                SeedCategoryDef("cat_home_internet", "Internet", "इंटरनेट / वाईफाई", "انٹرنیٹ", "wifi"),
                SeedCategoryDef("cat_home_mobile", "Mobile Recharge", "मोबाइल रिचार्ज", "موبائل ریچارج", "phone_android"),
                SeedCategoryDef("cat_home_furniture", "Furniture", "फर्नीचर", "فرنیچر", "chair"),
                SeedCategoryDef("cat_home_repairs", "Household Repairs", "घर की मरम्मत", "گھر کی مرمت", "build"),
                SeedCategoryDef("cat_home_clothes", "Clothes", "कपड़े", "کپڑے", "checkroom"),
                SeedCategoryDef("cat_home_petrol", "Petrol", "पेट्रोल / ईंधन", "پیٹرول", "local_gas_station"),
                SeedCategoryDef("cat_home_vehicle", "Vehicle Maintenance", "गाड़ी मरम्मत", "گاڑی کی مرمت", "directions_car"),
                SeedCategoryDef("cat_home_medical", "Medical", "दवाई / इलाज", "علاج / ادویات", "medical_services"),
                SeedCategoryDef("cat_home_education", "Education", "शिक्षा", "تعلیم", "school"),
                SeedCategoryDef("cat_home_other", "Other", "अन्य", "دیگر", "more_horiz"),
            ),
        ),
        SeedGroupDef(
            id = "grp_wife", kind = "EXPENSE",
            name = "Wife Expenses", nameHi = "बीवी का खर्च", nameUr = "بیوی کے اخراجات",
            iconKey = "favorite", colorHex = "#A21CAF",
            categories = listOf(
                SeedCategoryDef("cat_wife_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_wife_cosmetics", "Cosmetics", "कॉस्मेटिक्स / श्रृंगार", "کاسمیٹکس"),
                SeedCategoryDef("cat_wife_personal", "Personal Needs", "व्यक्तिगत जरूरत", "ذاتی ضروریات"),
                SeedCategoryDef("cat_wife_medicines", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_wife_shopping", "Shopping", "शॉपिंग", "شاپنگ"),
                SeedCategoryDef("cat_wife_mobile", "Mobile", "मोबाइल", "موبائل"),
                SeedCategoryDef("cat_wife_jewellery", "Jewellery", "गहने / आभूषण", "زیورات"),
                SeedCategoryDef("cat_wife_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_wife_gifts", "Gifts", "उपहार", "تحائف"),
                SeedCategoryDef("cat_wife_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_children", kind = "EXPENSE",
            name = "Children Expenses", nameHi = "बच्चों का खर्च", nameUr = "بچوں کے اخراجات",
            iconKey = "child_care", colorHex = "#0284C7",
            categories = listOf(
                SeedCategoryDef("cat_child_fees", "School Fees", "स्कूल फीस", "اسکول فیس"),
                SeedCategoryDef("cat_child_books", "Books", "किताबें", "کتابیں"),
                SeedCategoryDef("cat_child_stationery", "Stationery", "कॉपी / पेन", "اسٹیشنری"),
                SeedCategoryDef("cat_child_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_child_shoes", "Shoes", "जूते", "جوتے"),
                SeedCategoryDef("cat_child_food", "Food", "खान-पान", "کھانا"),
                SeedCategoryDef("cat_child_medicines", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_child_toys", "Toys", "खिलौने", "کھلونے"),
                SeedCategoryDef("cat_child_tuition", "Tuition", "ट्यूशन", "ٹیوشن"),
                SeedCategoryDef("cat_child_transport", "Transport", "आना-जाना / ट्रांसपोर्ट", "ٹرانسپورٹ"),
                SeedCategoryDef("cat_child_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_sons", kind = "EXPENSE",
            name = "Sons Expenses", nameHi = "बेटों का खर्च", nameUr = "بیٹوں کے اخراجات",
            iconKey = "boy", colorHex = "#0369A1",
            categories = listOf(
                SeedCategoryDef("cat_son_cash", "Cash Given Directly", "सीधे हाथ में पैसे दिए", "نقد رقم دی"),
                SeedCategoryDef("cat_son_education", "Education / Fees", "शिक्षा / फीस", "تعلیم"),
                SeedCategoryDef("cat_son_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_son_petrol", "Petrol / Travel", "पेट्रोल / यात्रा", "پیٹرول / سفر"),
                SeedCategoryDef("cat_son_medical", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_son_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_daughters", kind = "EXPENSE",
            name = "Daughters Expenses", nameHi = "बेटियों का खर्च", nameUr = "بیٹیوں کے اخراجات",
            iconKey = "girl", colorHex = "#BE185D",
            categories = listOf(
                SeedCategoryDef("cat_dau_cash", "Cash Given Directly", "सीधे हाथ में पैसे दिए", "نقد رقم دی"),
                SeedCategoryDef("cat_dau_education", "Education / Fees", "शिक्षा / फीस", "تعلیم"),
                SeedCategoryDef("cat_dau_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_dau_medical", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_dau_marriage", "Marriage Savings / Exp.", "शादी का खर्च", "شادی کے اخراجات"),
                SeedCategoryDef("cat_dau_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_brothers", kind = "EXPENSE",
            name = "Brothers Expenses", nameHi = "भाइयों का खर्च", nameUr = "بھائیوں کے اخراجات",
            iconKey = "group", colorHex = "#1D4ED8",
            categories = listOf(
                SeedCategoryDef("cat_bro_cash", "Cash Given", "सीधे पैसे दिए", "نقد رقم دی"),
                SeedCategoryDef("cat_bro_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_bro_petrol", "Petrol", "पेट्रोल", "پیٹرول"),
                SeedCategoryDef("cat_bro_food", "Food", "खान-पान", "کھانا"),
                SeedCategoryDef("cat_bro_education", "Education", "शिक्षा", "تعلیم"),
                SeedCategoryDef("cat_bro_medical", "Medical", "दवाई / इलाज", "علاج / ادویات"),
                SeedCategoryDef("cat_bro_personal", "Personal Needs", "व्यक्तिगत जरूरत", "ذاتی ضروریات"),
                SeedCategoryDef("cat_bro_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_bro_gifts", "Gifts", "उपहार", "تحائف"),
                SeedCategoryDef("cat_bro_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_sisters", kind = "EXPENSE",
            name = "Sisters Expenses", nameHi = "बहनों का खर्च", nameUr = "بہنوں کے اخراجات",
            iconKey = "diversity_1", colorHex = "#9333EA",
            categories = listOf(
                SeedCategoryDef("cat_sis_cash", "Cash Given", "सीधे पैसे दिए", "نقد رقم دی"),
                SeedCategoryDef("cat_sis_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_sis_education", "Education", "शिक्षा", "تعلیم"),
                SeedCategoryDef("cat_sis_medical", "Medical", "दवाई / इलाज", "علاج / ادویات"),
                SeedCategoryDef("cat_sis_gifts", "Gifts", "उपहार", "تحائف"),
                SeedCategoryDef("cat_sis_marriage", "Marriage Expenses", "शादी का खर्च", "شادی کے اخراجات"),
                SeedCategoryDef("cat_sis_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_sis_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_father", kind = "EXPENSE",
            name = "Father Expenses", nameHi = "पिता का खर्च", nameUr = "والد کے اخراجات",
            iconKey = "elderly", colorHex = "#0F766E",
            categories = listOf(
                SeedCategoryDef("cat_fat_cash", "Cash Given Directly", "पिता को सीधे हाथ में दिए", "والد کو نقد رقم دی"),
                SeedCategoryDef("cat_fat_household", "Household Expenses", "घरेलू खर्च (पिता हेतु)", "گھریلو اخراجات"),
                SeedCategoryDef("cat_fat_medicines", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_fat_treatment", "Medical Treatment", "इलाज / डॉक्टर", "علاج"),
                SeedCategoryDef("cat_fat_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_fat_food", "Food", "खान-पान", "کھانا"),
                SeedCategoryDef("cat_fat_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_fat_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_mother", kind = "EXPENSE",
            name = "Mother Expenses", nameHi = "माँ का खर्च", nameUr = "والدہ کے اخراجات",
            iconKey = "elderly_woman", colorHex = "#0E7490",
            categories = listOf(
                SeedCategoryDef("cat_mot_cash", "Cash Given Directly", "माँ को सीधे हाथ में दिए", "والدہ کو نقد رقم دی"),
                SeedCategoryDef("cat_mot_household", "Household Expenses", "घरेलू खर्च (माँ हेतु)", "گھریلو اخراجات"),
                SeedCategoryDef("cat_mot_medicines", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_mot_treatment", "Medical Treatment", "इलाज / डॉक्टर", "علاج"),
                SeedCategoryDef("cat_mot_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_mot_food", "Food", "खान-पान", "کھانا"),
                SeedCategoryDef("cat_mot_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_mot_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_parents", kind = "EXPENSE",
            name = "Parents Expenses", nameHi = "माता-पिता का खर्च", nameUr = "والدین کے اخراجات",
            iconKey = "family_restroom", colorHex = "#115E59",
            categories = listOf(
                SeedCategoryDef("cat_par_father_cash", "Money Given Directly to Father", "पिता को सीधे दिए", "والد کو براہِ راست دی رقم"),
                SeedCategoryDef("cat_par_mother_cash", "Money Given Directly to Mother", "माँ को सीधे दिए", "والدہ کو براہِ راست دی رقم"),
                SeedCategoryDef("cat_par_both_cash", "Money Given to Both Parents", "दोनों माता-पिता को दिए", "دونوں والدین کو دی رقم"),
                SeedCategoryDef("cat_par_household", "Household Expenses for Parents", "माता-पिता के घर का खर्च", "والدین کے گھر کے اخراجات"),
                SeedCategoryDef("cat_par_medicines", "Medicines", "दवाइयाँ", "ادویات"),
                SeedCategoryDef("cat_par_treatment", "Medical Treatment", "इलाज / हॉस्पिटल", "طبی علاج"),
                SeedCategoryDef("cat_par_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_par_food", "Food", "खान-पान", "کھانا"),
                SeedCategoryDef("cat_par_travel", "Travel", "यात्रा", "سفر"),
                SeedCategoryDef("cat_par_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_personal", kind = "EXPENSE",
            name = "Personal Expenses", nameHi = "व्यक्तिगत खर्च", nameUr = "ذاتی اخراجات",
            iconKey = "person", colorHex = "#4338CA",
            categories = listOf(
                SeedCategoryDef("cat_per_food", "Food & Tea", "खान-पान / चाय", "کھانا / چائے"),
                SeedCategoryDef("cat_per_clothes", "Clothes", "कपड़े", "کپڑے"),
                SeedCategoryDef("cat_per_travel", "Travel / Petrol", "यात्रा / पेट्रोल", "سفر / پیٹرول"),
                SeedCategoryDef("cat_per_mobile", "Mobile / Tech", "मोबाइल", "موبائل"),
                SeedCategoryDef("cat_per_health", "Health / Gym", "स्वास्थ्य", "صحت"),
                SeedCategoryDef("cat_per_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_relatives", kind = "EXPENSE",
            name = "Relatives Expenses", nameHi = "रिश्तेदारों का खर्च", nameUr = "رشتہ داروں کے اخراجات",
            iconKey = "groups", colorHex = "#B45309",
            categories = listOf(
                SeedCategoryDef("cat_rel_cash", "Cash / Help Given", "मदद / पैसे दिए", "امداد / نقد"),
                SeedCategoryDef("cat_rel_gifts", "Gifts / Shagun", "उपहार / शगुन", "تحائف"),
                SeedCategoryDef("cat_rel_events", "Weddings / Events", "शादी / कार्यक्रम", "تقریبات"),
                SeedCategoryDef("cat_rel_travel", "Hospitality / Travel", "मेहमाननवाजी / यात्रा", "مہمان نوازی"),
                SeedCategoryDef("cat_rel_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "grp_other_exp", kind = "EXPENSE",
            name = "Other Expenses", nameHi = "अन्य खर्च", nameUr = "دیگر اخراجات",
            iconKey = "category", colorHex = "#475569",
            categories = listOf(
                SeedCategoryDef("cat_oth_charity", "Charity / Zakat / Donation", "दान / ज़कात / मदद", "صدقہ / زکوٰۃ"),
                SeedCategoryDef("cat_oth_tax", "Tax / Bank Charges", "टैक्स / बैंक चार्ज", "ٹیکس"),
                SeedCategoryDef("cat_oth_misc", "Miscellaneous", "विविध", "متفرق"),
            ),
        ),
    )

    val incomeGroups: List<SeedGroupDef> = listOf(
        SeedGroupDef(
            id = "inc_salary", kind = "INCOME",
            name = "Salary Income", nameHi = "वेतन / सैलरी", nameUr = "تنخواہ",
            iconKey = "work", colorHex = "#0A6B4C",
            categories = listOf(
                SeedCategoryDef("cat_inc_sal_monthly", "Monthly Salary", "मासिक वेतन", "ماہانہ تنخواہ"),
                SeedCategoryDef("cat_inc_sal_bonus", "Bonus", "बोनस", "بونس"),
                SeedCategoryDef("cat_inc_sal_extra", "Extra Salary", "अतिरिक्त वेतन", "اضافی تنخواہ"),
            ),
        ),
        SeedGroupDef(
            id = "inc_teaching", kind = "INCOME",
            name = "Teaching Income", nameHi = "शिक्षण / ट्यूशन आय", nameUr = "تدریسی آمدنی",
            iconKey = "school", colorHex = "#0E7490",
            categories = listOf(
                SeedCategoryDef("cat_inc_tea_salary", "Monthly Teaching Salary", "शिक्षण वेतन", "تدریسی تنخواہ"),
                SeedCategoryDef("cat_inc_tea_tuition", "Tuition Fees", "ट्यूशन फीस", "ٹیوشن فیس"),
                SeedCategoryDef("cat_inc_tea_private", "Private Teaching", "प्राइवेट कोचिंग", "پرائیویٹ تدریس"),
                SeedCategoryDef("cat_inc_tea_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_business", kind = "INCOME",
            name = "Business Income", nameHi = "व्यापार आय", nameUr = "کاروباری آمدنی",
            iconKey = "store", colorHex = "#15803D",
            categories = listOf(
                SeedCategoryDef("cat_inc_bus_profit", "Business Profit", "व्यापार लाभ", "کاروباری منافع"),
                SeedCategoryDef("cat_inc_bus_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_shop", kind = "INCOME",
            name = "Shop Income", nameHi = "दुकान आय", nameUr = "دکان کی آمدنی",
            iconKey = "storefront", colorHex = "#166534",
            categories = listOf(
                SeedCategoryDef("cat_inc_shp_daily", "Daily Sales", "दैनिक बिक्री", "روزانہ فروخت"),
                SeedCategoryDef("cat_inc_shp_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_freelance", kind = "INCOME",
            name = "Freelancing Income", nameHi = "फ्रीलांसिंग आय", nameUr = "فری لانسنگ آمدنی",
            iconKey = "laptop", colorHex = "#0284C7",
            categories = listOf(
                SeedCategoryDef("cat_inc_frl_proj", "Project Payment", "प्रोजेक्ट भुगतान", "پروجیکٹ ادائیگی"),
                SeedCategoryDef("cat_inc_frl_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_agri", kind = "INCOME",
            name = "Agricultural Income", nameHi = "खेती / कृषि आय", nameUr = "زرعی آمدنی",
            iconKey = "grass", colorHex = "#65A30D",
            categories = listOf(
                SeedCategoryDef("cat_inc_agr_crop", "Crop Sale", "फसल बिक्री", "فصل کی فروخت"),
                SeedCategoryDef("cat_inc_agr_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_rent", kind = "INCOME",
            name = "Rent Income", nameHi = "किराया आय", nameUr = "کرایہ آمدنی",
            iconKey = "apartment", colorHex = "#B38022",
            categories = listOf(
                SeedCategoryDef("cat_inc_rnt_house", "House / Shop Rent", "मकान / दुकान किराया", "مکان / دکان کرایہ"),
                SeedCategoryDef("cat_inc_rnt_other", "Other", "अन्य", "دیگر"),
            ),
        ),
        SeedGroupDef(
            id = "inc_family", kind = "INCOME",
            name = "Family Income", nameHi = "पारिवारिक आय", nameUr = "خاندانی آمدنی",
            iconKey = "family_restroom", colorHex = "#0F766E",
            categories = listOf(
                SeedCategoryDef("cat_inc_fam_contrib", "Family Contribution", "परिवार योगदान", "خاندانی تعاون"),
            ),
        ),
        SeedGroupDef(
            id = "inc_relatives", kind = "INCOME",
            name = "Money Received from Relatives", nameHi = "रिश्तेदारों से प्राप्त", nameUr = "رشتہ داروں سے وصول",
            iconKey = "groups", colorHex = "#1D4ED8",
            categories = listOf(
                SeedCategoryDef("cat_inc_rel_rcv", "Received Money", "प्राप्त रकम", "وصول شدہ رقم"),
            ),
        ),
        SeedGroupDef(
            id = "inc_gifts", kind = "INCOME",
            name = "Gifts Received", nameHi = "उपहार / ईदी / शगुन", nameUr = "تحائف / عیدی",
            iconKey = "card_giftcard", colorHex = "#A21CAF",
            categories = listOf(
                SeedCategoryDef("cat_inc_gft_rcv", "Cash Gift", "नकद उपहार", "نقد تحفہ"),
            ),
        ),
        SeedGroupDef(
            id = "inc_other", kind = "INCOME",
            name = "Other Income", nameHi = "अन्य आय", nameUr = "دیگر آمدنی",
            iconKey = "savings", colorHex = "#475569",
            categories = listOf(
                SeedCategoryDef("cat_inc_oth_misc", "Miscellaneous Income", "विविध आय", "متفرق آمدنی"),
            ),
        ),
    )

    val paymentMethods: List<String> = listOf(
        "Cash", "UPI", "Google Pay", "PhonePe", "Bank Transfer", "Debit Card", "Credit Card", "Other"
    )

    val savingsGoals: List<SeedSavingsGoalDef> = listOf(
        SeedSavingsGoalDef("goal_emergency", "Emergency Savings", 100000.0, "#0C7489"),
        SeedSavingsGoalDef("goal_education", "Children's Education", 200000.0, "#0284C7"),
        SeedSavingsGoalDef("goal_marriage", "Marriage Savings", 500000.0, "#9333EA"),
        SeedSavingsGoalDef("goal_house", "House Savings", 1000000.0, "#0A6B4C"),
        SeedSavingsGoalDef("goal_personal", "Personal Savings", 50000.0, "#B38022"),
        SeedSavingsGoalDef("goal_other", "Other Savings", 25000.0, "#475569"),
    )

    val currencies: List<Pair<String, String>> = listOf(
        "INR" to "₹",
        "PKR" to "Rs",
        "BDT" to "৳",
        "NPR" to "रु",
        "USD" to "$",
        "SAR" to "﷼",
        "AED" to "د.إ",
        "EUR" to "€",
        "GBP" to "£",
    )
}
