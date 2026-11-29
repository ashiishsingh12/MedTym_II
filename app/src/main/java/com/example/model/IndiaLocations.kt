package com.example.model

/**
 * All 28 Indian States and 8 Union Territories along with major cities/districts for each.
 */
object IndiaLocations {

    val stateToCities: Map<String, List<String>> = linkedMapOf(
        "Andaman and Nicobar Islands" to listOf(
            "Bambooflat", "Car Nicobar", "Diglipur", "Ferrargunj", "Garacharma",
            "Hut Bay", "Mayabunder", "Port Blair", "Prothrapur", "Rangat"
        ),
        "Andhra Pradesh" to listOf(
            "Adoni", "Amalapuram", "Anakapalle", "Anantapur", "Bapatla", "Bhimavaram",
            "Chilakaluripet", "Chirala", "Chittoor", "Dharmavaram", "Eluru",
            "Gudivada", "Guntur", "Hindupur", "Kadapa", "Kakinada", "Kavali",
            "Kurnool", "Machilipatnam", "Madanapalle", "Mangalagiri", "Nandyal",
            "Narasaraopet", "Nellore", "Ongole", "Proddatur", "Rajahmundry",
            "Srikakulam", "Tadepalligudem", "Tadipatri", "Tenali", "Tirupati",
            "Vijayawada", "Visakhapatnam", "Vizianagaram"
        ),
        "Arunachal Pradesh" to listOf(
            "Along (Aalo)", "Bomdila", "Changlang", "Daporijo", "Deomali",
            "Itanagar", "Khonsa", "Naharlagun", "Namsai", "Pasighat",
            "Roing", "Seppa", "Tawang", "Tezu", "Ziro"
        ),
        "Assam" to listOf(
            "Barpeta", "Bongaigaon", "Dhubri", "Dibrugarh", "Diphu",
            "Goalpara", "Golaghat", "Guwahati", "Haflong", "Hailakandi",
            "Hojai", "Jorhat", "Karimganj", "Kokrajhar", "Lakhimpur",
            "Mangaldoi", "Nagaon", "Nalbari", "North Lakhimpur", "Rangia",
            "Sibsagar", "Silchar", "Tezpur", "Tinsukia"
        ),
        "Bihar" to listOf(
            "Araria", "Arrah", "Aurangabad", "Bagaha", "Begusarai",
            "Bettiah", "Bhagalpur", "Bihar Sharif", "Buxar", "Chhapra",
            "Darbhanga", "Dehri", "Gaya", "Gopalganj", "Hajipur",
            "Jamalpur", "Jamui", "Jehanabad", "Katihar", "Kishanganj",
            "Lakhisarai", "Madhepura", "Madhubani", "Motihari", "Munger",
            "Muzaffarpur", "Nawada", "Patna", "Purnia", "Saharsa",
            "Samastipur", "Sasaram", "Sitamarhi", "Siwan", "Supaul"
        ),
        "Chandigarh" to listOf(
            "Chandigarh", "Dhanas", "Manimajra", "Sector 17", "Sector 22"
        ),
        "Chhattisgarh" to listOf(
            "Ambikapur", "Baikunthpur", "Balod", "Baloda Bazar", "Bemetara",
            "Bhilai", "Bilaspur", "Chirmiri", "Dalli-Rajhara", "Dhamtari",
            "Durg", "Jagdalpur", "Janjgir", "Jashpur Nagar", "Kanker",
            "Kawardha", "Kondagaon", "Korba", "Mahasamund", "Mungeli",
            "Raigarh", "Raipur", "Rajnandgaon", "Surajpur"
        ),
        "Dadra and Nagar Haveli and Daman and Diu" to listOf(
            "Amli", "Daman", "Diu", "Naroli", "Silvassa"
        ),
        "Delhi" to listOf(
            "Central Delhi", "Dwarka", "East Delhi", "New Delhi", "North Delhi",
            "North East Delhi", "North West Delhi", "Rohini", "Shahdara",
            "South Delhi", "South East Delhi", "South West Delhi", "West Delhi"
        ),
        "Goa" to listOf(
            "Bicholim", "Canacona", "Curchorem", "Mapusa", "Margao",
            "Mormugao", "Panaji", "Ponda", "Quepem", "Sanquelim", "Vasco da Gama"
        ),
        "Gujarat" to listOf(
            "Ahmedabad", "Amreli", "Anand", "Ankleshwar", "Bharuch",
            "Bhavnagar", "Bhuj", "Botad", "Dahod", "Deesa",
            "Dwarka", "Gandhidham", "Gandhinagar", "Godhra", "Gondal",
            "Himatnagar", "Jamnagar", "Jetpur", "Junagadh", "Kalol",
            "Mehsana", "Morbi", "Nadiad", "Navsari", "Palanpur",
            "Patan", "Porbandar", "Rajkot", "Surat", "Surendranagar",
            "Vadodara", "Valsad", "Vapi", "Veraval"
        ),
        "Haryana" to listOf(
            "Ambala", "Bahadurgarh", "Bhiwani", "Charkhi Dadri", "Faridabad",
            "Fatehabad", "Gurugram", "Hansi", "Hisar", "Jhajjar",
            "Jind", "Kaithal", "Karnal", "Kurukshetra", "Mahendragarh",
            "Narnaul", "Narwana", "Palwal", "Panchkula", "Panipat",
            "Rewari", "Rohtak", "Sirsa", "Sonipat", "Thanesar", "Yamunanagar"
        ),
        "Himachal Pradesh" to listOf(
            "Baddi", "Bilaspur", "Chamba", "Dalhousie", "Dharamshala",
            "Hamirpur", "Kangra", "Keylong", "Kullu", "Manali",
            "Mandi", "Nahan", "Palampur", "Paonta Sahib", "Shimla",
            "Solan", "Sundarnagar", "Una"
        ),
        "Jammu and Kashmir" to listOf(
            "Anantnag", "Bandipora", "Baramulla", "Budgam", "Doda",
            "Ganderbal", "Jammu", "Kathua", "Kishtwar", "Kulgam",
            "Kupwara", "Poonch", "Pulwama", "Rajouri", "Ramban",
            "Reasi", "Samba", "Shopian", "Sopore", "Srinagar", "Udhampur"
        ),
        "Jharkhand" to listOf(
            "Bokaro Steel City", "Chaibasa", "Chatra", "Daltonganj (Medininagar)",
            "Deoghar", "Dhanbad", "Dumka", "Garhwa", "Giridih", "Godda",
            "Gumla", "Hazaribagh", "Jamshedpur", "Jamtara", "Khunti",
            "Koderma", "Latehar", "Lohardaga", "Pakur", "Phusro",
            "Ramgarh", "Ranchi", "Sahibganj", "Saraikela", "Simdega"
        ),
        "Karnataka" to listOf(
            "Bagalkot", "Ballari (Bellary)", "Belagavi (Belgaum)", "Bengaluru",
            "Bhadravati", "Bidar", "Chikkamagaluru", "Chitradurga", "Davanagere",
            "Dharwad", "Gadag-Betageri", "Gangavathi", "Hassan", "Haveri",
            "Hospet", "Hubballi (Hubli)", "Kalaburagi (Gulbarga)", "Karwar",
            "Kolar", "Koppal", "Mandya", "Mangaluru (Mangalore)", "Manipal",
            "Mysuru (Mysore)", "Raichur", "Ramanagara", "Robertsonpet",
            "Shivamogga (Shimoga)", "Tumakuru (Tumkur)", "Udupi",
            "Vijayapura (Bijapur)", "Yadgir"
        ),
        "Kerala" to listOf(
            "Alappuzha", "Aluva", "Changanassery", "Cherthala", "Idukki",
            "Kannur", "Kasaragod", "Kayamkulam", "Kochi", "Kollam",
            "Kottayam", "Kozhikode", "Kunnamkulam", "Malappuram", "Manjeri",
            "Munnar", "Nedumangad", "Neyyattinkara", "Palakkad", "Pathanamthitta",
            "Payyanur", "Perinthalmanna", "Ponnani", "Thalassery",
            "Thiruvananthapuram", "Thrissur", "Tirur", "Vatakara", "Wayanad"
        ),
        "Ladakh" to listOf(
            "Drass", "Diskit", "Kargil", "Leh", "Nubra", "Padum", "Zanskar"
        ),
        "Lakshadweep" to listOf(
            "Agatti", "Amini", "Andrott", "Bitra", "Chetlat",
            "Kadmat", "Kalpeni", "Kavaratti", "Kiltan", "Minicoy"
        ),
        "Madhya Pradesh" to listOf(
            "Balaghat", "Betul", "Bhind", "Bhopal", "Burhanpur",
            "Chhatarpur", "Chhindwara", "Damoh", "Datia", "Dewas",
            "Dhar", "Guna", "Gwalior", "Hoshangabad (Narmadapuram)", "Indore",
            "Itarsi", "Jabalpur", "Katni", "Khandwa", "Khargone",
            "Mandsaur", "Morena", "Murwara", "Neemuch", "Pithampur",
            "Ratlam", "Rewa", "Sagar", "Satna", "Sehore",
            "Seoni", "Shahdol", "Shivpuri", "Singrauli", "Ujjain", "Vidisha"
        ),
        "Maharashtra" to listOf(
            "Ahmednagar", "Akola", "Alibag", "Amravati", "Aurangabad (Chhatrapati Sambhajinagar)",
            "Baramati", "Beed", "Bhandara", "Bhiwandi", "Bhusawal",
            "Chandrapur", "Dhule", "Gondia", "Hingoli", "Ichalkaranji",
            "Jalgaon", "Jalna", "Kalyan-Dombivli", "Kolhapur", "Latur",
            "Malegaon", "Mira-Bhayandar", "Mumbai", "Nagpur", "Nanded",
            "Nandurbar", "Nashik", "Navi Mumbai", "Osmanabad (Dharashiv)",
            "Palghar", "Panvel", "Parbhani", "Pimpri-Chinchwad", "Pune",
            "Ratnagiri", "Sangli", "Satara", "Solapur", "Thane",
            "Ulhasnagar", "Vasai-Virar", "Wardha", "Washim", "Yavatmal"
        ),
        "Manipur" to listOf(
            "Bishnupur", "Chandel", "Churachandpur", "Imphal", "Jiribam",
            "Kakching", "Kangpokpi", "Senapati", "Tamenglong", "Thoubal", "Ukhrul"
        ),
        "Meghalaya" to listOf(
            "Baghmara", "Cherrapunji (Sohra)", "Jowai", "Mairang",
            "Nongpoh", "Nongstoin", "Resubelpara", "Shillong", "Tura", "Williamnagar"
        ),
        "Mizoram" to listOf(
            "Aizawl", "Champhai", "Kolasib", "Lawngtlai", "Lunglei",
            "Mamit", "Saiha", "Serchhip"
        ),
        "Nagaland" to listOf(
            "Chumoukedima", "Dimapur", "Kiphire", "Kohima", "Longleng",
            "Mokokchung", "Mon", "Peren", "Phek", "Tuensang", "Wokha", "Zunheboto"
        ),
        "Odisha" to listOf(
            "Angul", "Balangir", "Balasore", "Bargarh", "Baripada",
            "Berhampur", "Bhadrak", "Bhawanipatna", "Bhubaneswar", "Cuttack",
            "Dhenkanal", "Jagatsinghpur", "Jajpur", "Jeypore", "Jharsuguda",
            "Kendrapara", "Kendujhar (Keonjhar)", "Koraput", "Paradip",
            "Phulbani", "Puri", "Rayagada", "Rourkela", "Sambalpur", "Sundargarh"
        ),
        "Puducherry" to listOf(
            "Karaikal", "Mahe", "Oulgaret", "Puducherry", "Yanam"
        ),
        "Punjab" to listOf(
            "Abohar", "Amritsar", "Barnala", "Batala", "Bathinda",
            "Faridkot", "Fazilka", "Firozpur", "Gurdaspur", "Hoshiarpur",
            "Jalandhar", "Kapurthala", "Khanna", "Ludhiana", "Malerkotla",
            "Mansa", "Moga", "Mohali (SAS Nagar)", "Muktsar", "Nabha",
            "Pathankot", "Patiala", "Phagwara", "Rajpura", "Rupnagar",
            "Sangrur", "Tarn Taran", "Zirakpur"
        ),
        "Rajasthan" to listOf(
            "Ajmer", "Alwar", "Banswara", "Baran", "Barmer",
            "Beawar", "Bharatpur", "Bhilwara", "Bhiwadi", "Bikaner",
            "Bundi", "Chittorgarh", "Churu", "Dausa", "Dholpur",
            "Dungarpur", "Hanumangarh", "Jaipur", "Jaisalmer", "Jalore",
            "Jhalawar", "Jhunjhunu", "Jodhpur", "Karauli", "Kishangarh",
            "Kota", "Makrana", "Nagaur", "Pali", "Pratapgarh",
            "Rajsamand", "Sawai Madhopur", "Sikar", "Sirohi",
            "Sri Ganganagar", "Tonk", "Udaipur"
        ),
        "Sikkim" to listOf(
            "Gangtok", "Geyzing", "Jorethang", "Mangan", "Namchi",
            "Pakyong", "Rangpo", "Singtam", "Soreng"
        ),
        "Tamil Nadu" to listOf(
            "Ambur", "Arakkonam", "Ariyalur", "Chengalpattu", "Chennai",
            "Coimbatore", "Cuddalore", "Dharmapuri", "Dindigul", "Erode",
            "Hosur", "Kanchipuram", "Kanyakumari", "Karaikudi", "Karur",
            "Krishnagiri", "Kumbakonam", "Madurai", "Mayiladuthurai",
            "Nagapattinam", "Nagercoil", "Namakkal", "Ooty (Udhagamandalam)",
            "Perambalur", "Pollachi", "Pudukkottai", "Rajapalayam",
            "Ramanathapuram", "Ranipet", "Salem", "Sivakasi",
            "Thanjavur", "Theni", "Thoothukudi (Tuticorin)", "Tiruchirappalli",
            "Tirunelveli", "Tiruppur", "Tiruvallur", "Tiruvannamalai",
            "Vellore", "Viluppuram", "Virudhunagar"
        ),
        "Telangana" to listOf(
            "Adilabad", "Bhadrachalam", "Bhongir", "Bodhan", "Gadwal",
            "Hyderabad", "Jagtial", "Jangaon", "Kamareddy", "Karimnagar",
            "Khammam", "Kothagudem", "Mahabubnagar", "Mancherial", "Medak",
            "Miryalaguda", "Nagarkurnool", "Nalgonda", "Nirmal", "Nizamabad",
            "Peddapalli", "Ramagundam", "Sangareddy", "Secunderabad",
            "Siddipet", "Suryapet", "Vikarabad", "Wanaparthy", "Warangal"
        ),
        "Tripura" to listOf(
            "Agartala", "Ambassa", "Belonia", "Bishalgarh", "Dharmanagar",
            "Kailashahar", "Khowai", "Sonamura", "Teliamura", "Udaipur"
        ),
        "Uttar Pradesh" to listOf(
            "Agra", "Aligarh", "Ambedkar Nagar", "Amethi", "Amroha",
            "Ayodhya", "Azamgarh", "Baghpat", "Bahraich", "Ballia",
            "Banda", "Barabanki", "Bareilly", "Basti", "Bijnor",
            "Budaun", "Bulandshahr", "Chandauli", "Deoria", "Etah",
            "Etawah", "Farrukhabad", "Fatehpur", "Firozabad", "Ghaziabad",
            "Ghazipur", "Gonda", "Gorakhpur", "Greater Noida", "Hapur",
            "Hardoi", "Hathras", "Jaunpur", "Jhansi", "Kannauj",
            "Kanpur", "Kasganj", "Lakhimpur Kheri", "Lalitpur", "Lucknow",
            "Maharajganj", "Mainpuri", "Mathura", "Mau", "Meerut",
            "Mirzapur", "Moradabad", "Muzaffarnagar", "Noida", "Orai",
            "Pilibhit", "Pratapgarh", "Prayagraj", "Raebareli", "Rampur",
            "Saharanpur", "Sambhal", "Shahjahanpur", "Shamli", "Sitapur",
            "Sultanpur", "Unnao", "Varanasi"
        ),
        "Uttarakhand" to listOf(
            "Almora", "Bageshwar", "Champawat", "Dehradun", "Haldwani",
            "Haridwar", "Kashipur", "Khatima", "Kotdwar", "Mussoorie",
            "Nainital", "Pauri", "Pithoragarh", "Ramnagar", "Rishikesh",
            "Roorkee", "Rudraprayag", "Rudrapur", "Tehri", "Uttarkashi", "Vikasnagar"
        ),
        "West Bengal" to listOf(
            "Alipurduar", "Asansol", "Baharampur", "Balurghat", "Bankura",
            "Barasat", "Bardhaman (Burdwan)", "Barrackpore", "Basirhat",
            "Bishnupur", "Chinsurah", "Cooch Behar", "Darjeeling", "Durgapur",
            "English Bazar (Malda)", "Haldia", "Howrah", "Jalpaiguri",
            "Jhargram", "Kalimpong", "Kalyani", "Kharagpur", "Kolkata",
            "Krishnanagar", "Medinipur", "Nabadwip", "Purulia", "Raiganj",
            "Ranaghat", "Serampore", "Siliguri", "Tamluk"
        )
    )

    val allStates: List<String> = stateToCities.keys.sorted()

    fun citiesForState(stateName: String): List<String> {
        val trimmed = stateName.trim()
        if (trimmed.isEmpty()) return emptyList()
        val exact = stateToCities[trimmed]
        if (exact != null) return exact
        return stateToCities.entries
            .firstOrNull { it.key.equals(trimmed, ignoreCase = true) }
            ?.value
            ?: emptyList()
    }
}
