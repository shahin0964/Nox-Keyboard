import '../suggestions/dictionary_service.dart';
import 'avro_phonetic_data.dart';

class BanglaPhoneticEngine {
  static final BanglaPhoneticEngine _instance = BanglaPhoneticEngine._internal();
  factory BanglaPhoneticEngine() => _instance;
  BanglaPhoneticEngine._internal();

  // Common high-frequency phonetic dictionary mappings
  static const Map<String, String> _dictionary = {
    'ami': 'আমি',
    'amra': 'আমরা',
    'amar': 'আমার',
    'amader': 'আমাদের',
    'amake': 'আমাকে',
    'tumi': 'তুমি',
    'tomra': 'তোমরা',
    'tomar': 'তোমার',
    'tomader': 'তোমাদের',
    'tomake': 'তোমাকে',
    'apni': 'আপনি',
    'apnara': 'আপনারা',
    'apnar': 'আপনার',
    'apnader': 'আপনাদের',
    'she': 'সে',
    'tara': 'তারা',
    'tader': 'তাদের',
    'take': 'তাকে',
    'tini': 'তিনি',
    'bangla': 'বাংলা',
    'bangladesh': 'বাংলাদেশ',
    'ovro': 'অভ্র',
    'avro': 'অভ্র',
    'dhaka': 'ঢাকা',
    'assalamu': 'আসসালামু',
    'alaikum': 'আলাইকুম',
    'alhamdulillah': 'আলহামদুলিল্লাহ',
    'inshallah': 'ইনশাআল্লাহ',
    'mashallah': 'মাশাআল্লাহ',
    'subhanallah': 'সুবহানাল্লাহ',
    'shuvo': 'শুভ',
    'valo': 'ভালো',
    'valobashi': 'ভালোবাসি',
    'bhalobashi': 'ভালোবাসি',
    'bhalobasha': 'ভালোবাসা',
    'kemon': 'কেমন',
    'achen': 'আছেন',
    'acho': 'আছো',
    'achi': 'আছি',
    'ki': 'কী',
    'khobor': 'খবর',
    'dhonnobad': 'ধন্যবাদ',
    'shagotom': 'স্বাগতম',
    'shundor': 'সুন্দর',
    'desh': 'দেশ',
    'kichu': 'কিছু',
    'shomoy': 'সময়',
    'kaj': 'কাজ',
    'bhalo': 'ভালো',
    'khub': 'খুব',
    'onek': 'অনেক',
    'ekhon': 'এখন',
    'kokhon': 'কখন',
    'tokhon': 'তখন',
    'kothay': 'কোথায়',
    'keno': 'কেন',
    'kivabe': 'কীভাবে',
    'hobe': 'হবে',
    'hoyeche': 'হয়েছে',
    'hoye': 'হয়ে',
    'ache': 'আছে',
    'nai': 'নাই',
    'nei': 'নেই',
    'asche': 'আসছে',
    'ashbo': 'আসবো',
    'jachhi': 'যাচ্ছি',
    'jabo': 'যাবো',
    'dekhi': 'দেখি',
    'dekho': 'দেখো',
    'dekhun': 'দেখুন',
    'bolchi': 'বলছি',
    'bolbo': 'বলবো',
    'shunchen': 'শুনছেন',
    'shunchi': 'শুনছি',
    'chai': 'চাই',
    'chan': 'চান',
    'parbo': 'পারবো',
    'paren': 'পারেন',
    'shob': 'সব',
    'shobai': 'সবাই',
    'manush': 'মানুষ',
    'jibon': 'জীবন',
    'mon': 'মন',
    'bondhu': 'বন্ধু',
    'bhai': 'ভাই',
    'bon': 'বোন',
    'ma': 'মা',
    'baba': 'বাবা',
    'ghor': 'ঘর',
    'bari': 'বাড়ি',
    'shokal': 'সকাল',
    'dupur': 'দুপুর',
    'shondha': 'সন্ধ্যা',
    'raat': 'রাত',
    'din': 'দিন',
    'aaj': 'আজ',
    'kal': 'কাল',
    'porshu': 'পরশু',
    'bochor': 'বছর',
    'mash': 'মাস',
    'shoptaho': 'সপ্তাহ',
    'notun': 'নতুন',
    'puraton': 'পুরাতন',
    'shotti': 'সত্যি',
    'mitthe': 'মিথ্যা',
    'thik': 'ঠিক',
    'bhul': 'ভুল',
    'shanto': 'শান্ত',
    'alo': 'আলো',
    'andhar': 'অন্ধকার',
    'pani': 'পানি',
    'jol': 'জল',
    'khabar': 'খাবার',
    'cha': 'চা',
    'bhat': 'ভাত',
    'roti': 'রুটি',
    'mach': 'মাছ',
    'mangsho': 'মাংস',
    'sobji': 'সবজি',
    'fol': 'ফল',
    'boi': 'বই',
    'katha': 'কথা',
    'gaan': 'গান',
    'chobi': 'ছবি',
    'mobile': 'মোবাইল',
    'phone': 'ফোন',
    'computer': 'কম্পিউটার',
    'internet': 'ইন্টারনেট',
    'shikha': 'শিক্ষা',
    'school': 'স্কুল',
    'college': 'কলেজ',
    'university': 'বিশ্ববিদ্যালয়',
    'office': 'অফিস',
    'bazar': 'বাজার',
    'dokan': 'দোকান',
    'rasta': 'রাস্তা',
    'gari': 'গাড়ি',
    'train': 'ট্রেন',
    'bristy': 'বৃষ্টি',
    'rod': 'রোদ',
    'batas': 'বাতাস',
    'akash': 'আকাশ',
    'nodi': 'নদী',
    'shaghor': 'সাগর',
    'pahar': 'পাহাড়',
    'gram': 'গ্রাম',
    'shohor': 'শহর',
    'nam': 'নাম',
    'kothao': 'কোথাও',
    'ekta': 'একটা',
    'duto': 'দুটো',
    'tin': 'তিন',
    'char': 'চার',
    'paach': 'পাঁচ',
    'choy': 'ছয়',
    'shaat': 'সাত',
    'aat': 'আট',
    'noy': 'নয়',
    'dosh': 'দশ',
    'shoto': 'শত',
    'hazar': 'হাজার',
    'lakh': 'লাখ',
    'koti': 'কোটি',
    'prothom': 'প্রথম',
    'shesh': 'শেষ',
    'shuru': 'শুরু',
    'kintu': 'কিন্তু',
    'ebong': 'এবং',
    'othoba': 'অথবা',
    'karon': 'কারণ',
    'tai': 'তাই',
    'tobu': 'তবু',
    'jodi': 'যদি',
    'tobe': 'তবে',
    'shathe': 'সাথে',
    'por': 'পর',
    'age': 'আগে',
    'majhe': 'মাঝে',
    'bhetore': 'ভেতরে',
    'baire': 'বাইরে',
    'upore': 'উপরে',
    'niche': 'নিচে',
    'samne': 'সামনে',
    'pichone': 'পেছনে',
    'kache': 'কাছে',
    'dure': 'দূরে',
    'choto': 'ছোট',
    'boro': 'বড়',
    'esho': 'এসো',
    'ashun': 'আসুন',
    'jaan': 'যান',
    'jao': 'যাও',
    'koro': 'করো',
    'korun': 'করুন',
    'korchi': 'করছি',
    'korbo': 'করবো',
    'khushi': 'খুশি',
    'duhkho': 'দুঃখ',
    'koshto': 'কষ্ট',
    'anondo': 'আনন্দ',
    'bhalo_theko': 'ভালো থেকো',
    'shubhokal': 'শুভ সকাল',
    'shubhoraat': 'শুভ রাত্রি',
    // Common Banglish / SMS shorthand & everyday words
    'kmn': 'কেমন',
    'vlo': 'ভালো',
    'bhaloi': 'ভালোই',
    'tmi': 'তুমি',
    'tmr': 'তোমার',
    'amr': 'আমার',
    'apn': 'আপনি',
    'kn': 'কেন',
    'kno': 'কেন',
    'accha': 'আচ্ছা',
    'acha': 'আচ্ছা',
    'ase': 'আছে',
    'lagbe': 'লাগবে',
    'khabo': 'খাবো',
    'ghum': 'ঘুম',
    'ajke': 'আজকে',
    'kalke': 'কালকে',
    'bikel': 'বিকেল',
    'sakal': 'সকাল',
    'vai': 'ভাই',
    'vaiya': 'ভাইয়া',
    'apu': 'আপু',
    'kotha': 'কথা',
    'shomoshya': 'সমস্যা',
    'shomossha': 'সমস্যা',
    'shomadhan': 'সমাধান',
    'proyojon': 'প্রয়োজন',
    'dorkar': 'দরকার',
    'korte': 'করতে',
    'korso': 'করছো',
    'korcho': 'করছো',
    'korsen': 'করছেন',
    'korchen': 'করছেন',
    'asbo': 'আসবো',
    'ashchi': 'আসছি',
    'shuno': 'শুনো',
    'shunun': 'শুনুন',
    'boli': 'বলি',
    'sundor': 'সুন্দর',
    'chinta': 'চিন্তা',
    'obostha': 'অবস্থা',
    'ektu': 'একটু',
    'ekdom': 'একদম',
    'onno': 'অন্য',
    'aar': 'আর',
    'toh': 'তো',
    'naki': 'নাকি',
    'kobe': 'কবে',
    'koto': 'কত',
    'eid': 'ঈদ',
    'mubarak': 'মোবারক',
    'ramadan': 'রমজান',
    'namaz': 'নামাজ',
    'dua': 'দোয়া',
    'doya': 'দোয়া',
    'maaf': 'মাফ',
    'bishwas': 'বিশ্বাস',
    'mittha': 'মিথ্যা',
    'prem': 'প্রেম',
    'swapno': 'স্বপ্ন',
    'shopno': 'স্বপ্ন',
    'bristi': 'বৃষ্টি',
    'brishti': 'বৃষ্টি',
    'kormo': 'কর্ম',
    'dhormo': 'ধর্ম',
    'ortho': 'অর্থ',
    'surjo': 'সূর্য',
    'borno': 'বর্ণ',
    'sorbo': 'সর্ব',
  };

  // Common English loanwords & everyday English words mapped to natural Bangla
  // spelling (used when typing English words in Avro mode, e.g. option -> অপশন).
  static const Map<String, String> _englishToBangla = {
    // Tech, apps & UI
    'option': 'অপশন',
    'options': 'অপশনস',
    'setting': 'সেটিং',
    'settings': 'সেটিংস',
    'update': 'আপডেট',
    'download': 'ডাউনলোড',
    'upload': 'আপলোড',
    'install': 'ইনস্টল',
    'uninstall': 'আনইনস্টল',
    'screen': 'স্ক্রিন',
    'screenshot': 'স্ক্রিনশট',
    'keyboard': 'কিবোর্ড',
    'button': 'বাটন',
    'click': 'ক্লিক',
    'link': 'লিংক',
    'copy': 'কপি',
    'paste': 'পেস্ট',
    'delete': 'ডিলিট',
    'edit': 'এডিট',
    'save': 'সেভ',
    'share': 'শেয়ার',
    'search': 'সার্চ',
    'select': 'সিলেক্ট',
    'cancel': 'ক্যানসেল',
    'confirm': 'কনফার্ম',
    'submit': 'সাবমিট',
    'login': 'লগইন',
    'logout': 'লগআউট',
    'password': 'পাসওয়ার্ড',
    'account': 'অ্যাকাউন্ট',
    'profile': 'প্রোফাইল',
    'message': 'মেসেজ',
    'comment': 'কমেন্ট',
    'post': 'পোস্ট',
    'like': 'লাইক',
    'follow': 'ফলো',
    'subscribe': 'সাবস্ক্রাইব',
    'notification': 'নোটিফিকেশন',
    'version': 'ভার্সন',
    'system': 'সিস্টেম',
    'server': 'সার্ভার',
    'network': 'নেটওয়ার্ক',
    'wifi': 'ওয়াইফাই',
    'data': 'ডাটা',
    'browser': 'ব্রাউজার',
    'website': 'ওয়েবসাইট',
    'google': 'গুগল',
    'youtube': 'ইউটিউব',
    'facebook': 'ফেসবুক',
    'whatsapp': 'হোয়াটসঅ্যাপ',
    'instagram': 'ইনস্টাগ্রাম',
    'messenger': 'মেসেঞ্জার',
    'telegram': 'টেলিগ্রাম',
    'tiktok': 'টিকটক',
    'video': 'ভিডিও',
    'audio': 'অডিও',
    'photo': 'ফটো',
    'image': 'ইমেজ',
    'camera': 'ক্যামেরা',
    'gallery': 'গ্যালারি',
    'folder': 'ফোল্ডার',
    'file': 'ফাইল',
    'battery': 'ব্যাটারি',
    'charge': 'চার্জ',
    'charger': 'চার্জার',
    'storage': 'স্টোরেজ',
    'memory': 'মেমোরি',
    'backup': 'ব্যাকআপ',
    'restore': 'রিস্টোর',
    'restart': 'রিস্টার্ট',
    'reset': 'রিসেট',
    'error': 'এরর',
    'problem': 'প্রবলেম',
    'issue': 'ইস্যু',
    'fix': 'ফিক্স',
    'bug': 'বাগ',
    'test': 'টেস্ট',
    'check': 'চেক',
    'open': 'ওপেন',
    'close': 'ক্লোজ',
    'start': 'স্টার্ট',
    'stop': 'স্টপ',
    'play': 'প্লে',
    'pause': 'পজ',
    'next': 'নেক্সট',
    'back': 'ব্যাক',
    'home': 'হোম',
    'menu': 'মেনু',
    'theme': 'থিম',
    'dark': 'ডার্ক',
    'light': 'লাইট',
    'mode': 'মোড',
    'auto': 'অটো',
    'manual': 'ম্যানুয়াল',
    'normal': 'নরমাল',
    'default': 'ডিফল্ট',
    'custom': 'কাস্টম',
    'design': 'ডিজাইন',
    'style': 'স্টাইল',
    'color': 'কালার',
    'size': 'সাইজ',
    'font': 'ফন্ট',
    'text': 'টেক্সট',
    'space': 'স্পেস',
    'enter': 'এন্টার',
    'shift': 'শিফট',
    'control': 'কন্ট্রোল',
    'navigation': 'নেভিগেশন',
    'panel': 'প্যানেল',
    'scroll': 'স্ক্রল',
    'swipe': 'সোয়াইপ',
    'touch': 'টাচ',
    'type': 'টাইপ',
    'typing': 'টাইপিং',
    'voice': 'ভয়েস',
    'call': 'কল',
    'number': 'নাম্বার',
    'contact': 'কন্টাক্ট',
    'location': 'লোকেশন',
    'map': 'ম্যাপ',
    'gps': 'জিপিএস',
    'bluetooth': 'ব্লুটুথ',
    'hotspot': 'হটস্পট',
    'android': 'অ্যান্ড্রয়েড',
    'iphone': 'আইফোন',
    'laptop': 'ল্যাপটপ',
    'desktop': 'ডেস্কটপ',
    'tablet': 'ট্যাবলেট',
    'software': 'সফটওয়্যার',
    'hardware': 'হার্ডওয়্যার',
    'app': 'অ্যাপ',
    'apps': 'অ্যাপস',
    'game': 'গেম',
    'games': 'গেমস',
    'online': 'অনলাইন',
    'offline': 'অফলাইন',
    'status': 'স্ট্যাটাস',
    'story': 'স্টোরি',
    'group': 'গ্রুপ',
    'chat': 'চ্যাট',
    'channel': 'চ্যানেল',
    'page': 'পেজ',
    'admin': 'অ্যাডমিন',
    'user': 'ইউজার',
    'member': 'মেম্বার',
    'code': 'কোড',
    'github': 'গিটহাব',
    'build': 'বিল্ড',
    'release': 'রিলিজ',
    'push': 'পুশ',
    'pull': 'পুল',
    'commit': 'কমিট',
    'project': 'প্রজেক্ট',
    'feature': 'ফিচার',
    'permission': 'পারমিশন',
    'privacy': 'প্রাইভেসি',
    'security': 'সিকিউরিটি',
    'verify': 'ভেরিফাই',
    'verification': 'ভেরিফিকেশন',
    'otp': 'ওটিপি',
    'pin': 'পিন',
    'lock': 'লক',
    'unlock': 'আনলক',
    'fingerprint': 'ফিঙ্গারপ্রিন্ট',
    'clipboard': 'ক্লিপবোর্ড',
    'emoji': 'ইমোজি',
    'sticker': 'স্টিকার',
    'language': 'ল্যাঙ্গুয়েজ',
    'english': 'ইংলিশ',
    'suggestion': 'সাজেশন',
    'suggestions': 'সাজেশনস',
    'dictionary': 'ডিকশনারি',
    'translate': 'ট্রান্সলেট',
    'translation': 'ট্রান্সলেশন',
    // Common -tion / -sion / academic & daily words
    'action': 'অ্যাকশন',
    'station': 'স্টেশন',
    'function': 'ফাংশন',
    'section': 'সেকশন',
    'question': 'কোয়েশ্চন',
    'mention': 'মেনশন',
    'attention': 'অ্যাটেনশন',
    'information': 'ইনফরমেশন',
    'application': 'অ্যাপ্লিকেশন',
    'education': 'এডুকেশন',
    'condition': 'কন্ডিশন',
    'position': 'পজিশন',
    'solution': 'সলিউশন',
    'connection': 'কানেকশন',
    'collection': 'কালেকশন',
    'selection': 'সিলেকশন',
    'direction': 'ডিরেকশন',
    'protection': 'প্রোটেকশন',
    'reaction': 'রিঅ্যাকশন',
    'relation': 'রিলেশন',
    'tension': 'টেনশন',
    'mission': 'মিশন',
    'session': 'সেশন',
    'decision': 'ডিসিশন',
    'division': 'ডিভিশন',
    'television': 'টেলিভিশন',
    'vision': 'ভিশন',
    'fashion': 'ফ্যাশন',
    'passion': 'প্যাশন',
    'nation': 'নেশন',
    'national': 'ন্যাশনাল',
    'international': 'ইন্টারন্যাশনাল',
    'emotion': 'ইমোশন',
    'motion': 'মোশন',
    'promotion': 'প্রমোশন',
    'donation': 'ডোনেশন',
    'vacation': 'ভ্যাকেশন',
    'celebration': 'সেলিব্রেশন',
    'operation': 'অপারেশন',
    'generation': 'জেনারেশন',
    'registration': 'রেজিস্ট্রেশন',
    'communication': 'কমিউনিকেশন',
    'organization': 'অর্গানাইজেশন',
    'presentation': 'প্রেজেন্টেশন',
    'conversation': 'কনভারসেশন',
    'description': 'ডেসক্রিপশন',
    'subscription': 'সাবস্ক্রিপশন',
    'transaction': 'ট্রানজেকশন',
    'production': 'প্রোডাকশন',
    'introduction': 'ইন্ট্রোডাকশন',
    'instruction': 'ইন্সট্রাকশন',
    'construction': 'কনস্ট্রাকশন',
    // Everyday English words used in Bangla
    'time': 'টাইম',
    'date': 'ডেট',
    'today': 'টুডে',
    'tomorrow': 'টুমরো',
    'morning': 'মর্নিং',
    'night': 'নাইট',
    'sorry': 'সরি',
    'thanks': 'থ্যাংকস',
    'thank': 'থ্যাংক',
    'welcome': 'ওয়েলকাম',
    'please': 'প্লিজ',
    'okay': 'ওকে',
    'hello': 'হ্যালো',
    'friend': 'ফ্রেন্ড',
    'friends': 'ফ্রেন্ডস',
    'family': 'ফ্যামিলি',
    'student': 'স্টুডেন্ট',
    'teacher': 'টিচার',
    'class': 'ক্লাস',
    'exam': 'এক্সাম',
    'result': 'রেজাল্ট',
    'subject': 'সাবজেক্ট',
    'homework': 'হোমওয়ার্ক',
    'doctor': 'ডাক্তার',
    'hospital': 'হসপিটাল',
    'medicine': 'মেডিসিন',
    'police': 'পুলিশ',
    'bank': 'ব্যাংক',
    'card': 'কার্ড',
    'cash': 'ক্যাশ',
    'money': 'মানি',
    'price': 'প্রাইস',
    'discount': 'ডিসকাউন্ট',
    'offer': 'অফার',
    'order': 'অর্ডার',
    'delivery': 'ডেলিভারি',
    'market': 'মার্কেট',
    'shop': 'শপ',
    'shopping': 'শপিং',
    'ticket': 'টিকিট',
    'bus': 'বাস',
    'bike': 'বাইক',
    'car': 'কার',
    'flight': 'ফ্লাইট',
    'airport': 'এয়ারপোর্ট',
    'hotel': 'হোটেল',
    'restaurant': 'রেস্টুরেন্ট',
    'coffee': 'কফি',
    'pizza': 'পিজ্জা',
    'burger': 'বার্গার',
    'cake': 'কেক',
    'ice': 'আইস',
    'cream': 'ক্রিম',
    'water': 'ওয়াটার',
    'bottle': 'বোতল',
    'glass': 'গ্লাস',
    'table': 'টেবিল',
    'chair': 'চেয়ার',
    'room': 'রুম',
    'house': 'হাউস',
    'flat': 'ফ্ল্যাট',
    'building': 'বিল্ডিং',
    'floor': 'ফ্লোর',
    'door': 'ডোর',
    'window': 'উইন্ডো',
    'fan': 'ফ্যান',
    'switch': 'সুইচ',
    'current': 'কারেন্ট',
    'power': 'পাওয়ার',
    'service': 'সার্ভিস',
    'support': 'সাপোর্ট',
    'help': 'হেল্প',
    'plan': 'প্ল্যান',
    'idea': 'আইডিয়া',
    'work': 'ওয়ার্ক',
    'job': 'জব',
    'salary': 'স্যালারি',
    'company': 'কোম্পানি',
    'business': 'বিজনেস',
    'meeting': 'মিটিং',
    'report': 'রিপোর্ট',
    'note': 'নোট',
    'list': 'লিস্ট',
    'point': 'পয়েন্ট',
    'line': 'লাইন',
    'part': 'পার্ট',
    'full': 'ফুল',
    'half': 'হাফ',
    'extra': 'এক্সট্রা',
    'special': 'স্পেশাল',
    'important': 'ইম্পর্ট্যান্ট',
    'urgent': 'আর্জেন্ট',
    'simple': 'সিম্পল',
    'easy': 'ইজি',
    'hard': 'হার্ড',
    'fast': 'ফাস্ট',
    'slow': 'স্লো',
    'high': 'হাই',
    'low': 'লো',
    'best': 'বেস্ট',
    'good': 'গুড',
    'nice': 'নাইস',
    'cool': 'কুল',
    'super': 'সুপার',
    'awesome': 'অসাম',
    'perfect': 'পারফেক্ট',
    'ready': 'রেডি',
    'busy': 'বিজি',
    'free': 'ফ্রি',
    'right': 'রাইট',
    'wrong': 'রং',
    'true': 'ট্রু',
    'false': 'ফলস',
    'change': 'চেঞ্জ',
    'chance': 'চান্স',
    'choice': 'চয়েস',
    'place': 'প্লেস',
    'face': 'ফেস',
    'same': 'সেম',
    'side': 'সাইড',
    'inside': 'ইনসাইড',
    'outside': 'আউটসাইড',
    'public': 'পাবলিক',
    'private': 'প্রাইভেট',
    'local': 'লোকাল',
    'global': 'গ্লোবাল',
    'social': 'সোশ্যাল',
    'media': 'মিডিয়া',
    'news': 'নিউজ',
    'movie': 'মুভি',
    'music': 'মিউজিক',
    'match': 'ম্যাচ',
    'cricket': 'ক্রিকেট',
    'football': 'ফুটবল',
    'team': 'টিম',
    'player': 'প্লেয়ার',
    'score': 'স্কোর',
    'final': 'ফাইনাল',
    'level': 'লেভেল',
    'smart': 'স্মার্ট',
    'watch': 'ওয়াচ',
    'sound': 'সাউন্ড',
    'volume': 'ভলিউম',
    'display': 'ডিসপ্লে',
    'flash': 'ফ্ল্যাশ',
    'zoom': 'জুম',
    'focus': 'ফোকাস',
    'filter': 'ফিল্টার',
    'frame': 'ফ্রেম',
    'border': 'বর্ডার',
    'shadow': 'শ্যাডো',
    'icon': 'আইকন',
    'logo': 'লোগো',
    'banner': 'ব্যানার',
    'box': 'বক্স',
    'view': 'ভিউ',
    'grid': 'গ্রিড',
    'tab': 'ট্যাব',
    'drag': 'ড্র্যাগ',
    'drop': 'ড্রপ',
    'tap': 'ট্যাপ',
    'hold': 'হোল্ড',
    'press': 'প্রেস',
    'clear': 'ক্লিয়ার',
    'clean': 'ক্লিন',
    'refresh': 'রিফ্রেশ',
    'reload': 'রিলোড',
    'loading': 'লোডিং',
    'sync': 'সিঙ্ক',
    'connect': 'কানেক্ট',
    'disconnect': 'ডিসকানেক্ট',
    'import': 'ইমপোর্ট',
    'export': 'এক্সপোর্ট',
    'print': 'প্রিন্ট',
    'scan': 'স্ক্যান',
    'send': 'সেন্ড',
    'receive': 'রিসিভ',
    'reply': 'রিপ্লাই',
    'forward': 'ফরওয়ার্ড',
    'block': 'ব্লক',
    'unblock': 'আনব্লক',
    'mute': 'মিউট',
    'unmute': 'আনমিউট',
    'hide': 'হাইড',
    'show': 'শো',
    'enable': 'এনাবল',
    'disable': 'ডিসাবল',
    'active': 'অ্যাক্টিভ',
    'inactive': 'ইনঅ্যাক্টিভ',
    'store': 'স্টোর',
    'playstore': 'প্লেস্টোর',
  };

  // Check direct Banglish shorthand match (kmn, vlo, ami …)
  String? getExactWord(String roman) {
    return _dictionary[roman.toLowerCase()];
  }

  // ---------------------------------------------------------------------------
  // Learned choices: when the user picks a word from the suggestion strip for a
  // given roman spelling, that word becomes the first choice next time (Gboard
  // behaviour). Stored by KeyboardEngine via PreferencesHelper.
  // ---------------------------------------------------------------------------
  final Map<String, String> _learnedChoices = {};

  void loadLearnedChoices(Map<String, String> map) {
    _learnedChoices
      ..clear()
      ..addAll(map);
  }

  void learnChoice(String roman, String bangla) {
    final key = roman.toLowerCase();
    if (key.isEmpty || bangla.isEmpty) return;
    _learnedChoices[key] = bangla;
  }

  void forgetChoice(String roman) {
    _learnedChoices.remove(roman.toLowerCase());
  }

  String? learnedChoice(String roman) => _learnedChoices[roman.toLowerCase()];

  /// The word shown while composing AND committed on space.
  /// Both always come from here, so what the user sees is exactly what gets typed.
  String getTopCandidate(String roman) {
    final list = getPhoneticSuggestions(roman, limit: 1);
    return list.isNotEmpty ? list.first : parse(roman);
  }

  /// Normalises spelling ambiguities that Banglish cannot express
  /// (ি/ী, ু/ূ, শ/ষ/স, ণ/ন, final ো, hasanta …) so we can tell when a dictionary
  /// word is "the same word" as the Avro transliteration.
  static String _norm(String w) {
    final sb = StringBuffer();
    for (int i = 0; i < w.length; i++) {
      var c = w[i];
      switch (c) {
        case 'ী':
          c = 'ি';
          break;
        case 'ূ':
          c = 'ু';
          break;
        case 'ঈ':
          c = 'ই';
          break;
        case 'ঊ':
          c = 'উ';
          break;
        case 'শ':
        case 'ষ':
          c = 'স';
          break;
        case 'ণ':
          c = 'ন';
          break;
        case 'য':
          c = 'জ';
          break;
        case 'ৎ':
          c = 'ত';
          break;
        case '্':
        case 'ো':
        case 'ঁ':
          c = '';
          break;
      }
      sb.write(c);
    }
    return sb.toString();
  }

  // Get smart phonetic candidates backed by the 18,000+ word Bangla dictionary.
  // Index 0 is the best guess (Gboard-style), the raw Avro transliteration is
  // always present so names and new words can still be typed exactly.
  List<String> getPhoneticSuggestions(String roman, {int limit = 5}) {
    if (roman.isEmpty) return [];
    final clean = roman.toLowerCase();
    final List<String> results = [];
    void add(String? w) {
      if (w == null || w.isEmpty || results.contains(w)) return;
      results.add(w);
    }

    final dict = DictionaryService();
    final avro = parse(roman);
    final avroInDict = dict.containsExact(avro, 'bn_BD');

    // Tier A — confident first choices
    add(_learnedChoices[clean]);
    add(_dictionary[clean]);
    if (avroInDict) add(avro);
    final engBn = _englishToBangla[clean];
    if (engBn != null) add(engBn);

    // Dictionary words that are spelling-equivalent to the Avro output
    final variants = _generatePhoneticVariants(avro);
    final List<MapEntry<String, int>> rankedDictHits = [];
    for (final v in variants) {
      if (v.isEmpty || v == avro) continue;
      if (dict.containsExact(v, 'bn_BD')) {
        rankedDictHits.add(MapEntry(v, dict.getWordRank(v, 'bn_BD')));
      }
    }
    rankedDictHits.sort((a, b) => a.value.compareTo(b.value));

    final skeletonHits = clean.length >= 2
        ? dict.searchBnPhonetic(clean, avro, limit: 6)
        : const <String>[];

    final avroNorm = _norm(avro);
    String? strong;
    for (final w in [...rankedDictHits.map((e) => e.key), ...skeletonHits]) {
      // Only common words may replace the literal Avro output (keeps names intact).
      if (_norm(w) == avroNorm && dict.getWordRank(w, 'bn_BD') < 4000) {
        strong = w;
        break;
      }
    }
    // A high-frequency word with identical consonant skeleton & vowel pattern
    if (strong == null && skeletonHits.isNotEmpty && clean.length >= 3) {
      final first = skeletonHits.first;
      if (dict.getWordRank(first, 'bn_BD') < 3000 &&
          DictionaryService.banglaToPhoneticSkeleton(first) ==
              DictionaryService.romanToPhoneticSkeleton(clean) &&
          _vowelShape(first) == _vowelShape(avro)) {
        strong = first;
      }
    }
    if (results.isEmpty) add(strong);

    // Inflected forms (dhakar -> ঢাকার, desher -> দেশের, optiongulo -> অপশনগুলো)
    if (results.isEmpty && clean.length >= 4) {
      add(_tryInflectedBangla(clean, dict));
    }

    // Rule-based English pronunciation -> Bangla transliteration for valid English words
    // not covered by the curated loanword map (e.g. caption -> ক্যাপশন, adoption -> অ্যাডপশন).
    String? ruleEngBn;
    if (engBn == null &&
        _dictionary[clean] == null &&
        clean.length >= 4 &&
        dict.containsExact(clean, 'en_US')) {
      final candidate = _transliterateEnglishToBangla(clean);
      if (candidate.isNotEmpty && candidate != avro) {
        ruleEngBn = candidate;
      }
    }
    if (results.isEmpty && ruleEngBn != null) {
      add(ruleEngBn);
    }

    // Exact Avro output is always available (first when nothing better is known)
    add(avro);
    add(ruleEngBn);
    add(strong);

    for (final hit in rankedDictHits) {
      add(hit.key);
    }
    for (final sh in skeletonHits) {
      add(sh);
    }
    if (results.length < limit) add(_tryInflectedBangla(clean, dict));

    // Banglish shorthand & English loanword prefix completions
    if (results.length < limit) {
      for (final entry in _dictionary.entries) {
        if (results.length >= limit) break;
        if (entry.key.length > clean.length && entry.key.startsWith(clean)) add(entry.value);
      }
    }
    if (results.length < limit && clean.length >= 3) {
      for (final entry in _englishToBangla.entries) {
        if (results.length >= limit) break;
        if (entry.key.length > clean.length && entry.key.startsWith(clean)) add(entry.value);
      }
    }

    // Prefix completions from the full Bangla dictionary
    if (results.length < limit && avro.isNotEmpty && clean.length >= 2) {
      for (final bp in dict.searchPrefix(avro, 'bn_BD', limit: limit)) {
        if (results.length >= limit) break;
        add(bp);
      }
    }

    return results.take(limit).toList();
  }

  static String _vowelShape(String s) {
    final sb = StringBuffer();
    for (int i = 0; i < s.length; i++) {
      switch (s[i]) {
        case 'আ':
        case 'া':
          sb.write('a');
          break;
        case 'ই':
        case 'ঈ':
        case 'ি':
        case 'ী':
          sb.write('i');
          break;
        case 'উ':
        case 'ঊ':
        case 'ু':
        case 'ূ':
          sb.write('u');
          break;
        case 'এ':
        case 'ে':
          sb.write('e');
          break;
        case 'ৈ':
        case 'ঐ':
          sb.write('y');
          break;
        case 'ৌ':
        case 'ঔ':
          sb.write('w');
          break;
      }
    }
    return sb.toString();
  }

  String? _tryInflectedBangla(String clean, DictionaryService dict) {
    const suffixes = [
      MapEntry('gulo', 'গুলো'),
      MapEntry('der', 'দের'),
      MapEntry('er', 'ের'),
      MapEntry('r', 'র'),
      MapEntry('te', 'তে'),
      MapEntry('ke', 'কে'),
      MapEntry('ra', 'রা'),
      MapEntry('ta', 'টা'),
      MapEntry('ti', 'টি'),
      MapEntry('ay', 'ায়'),
    ];
    for (final s in suffixes) {
      if (clean.endsWith(s.key) && clean.length - s.key.length >= 2) {
        final rootRoman = clean.substring(0, clean.length - s.key.length);
        final rootBn = _dictionary[rootRoman] ??
            _englishToBangla[rootRoman] ??
            dict.searchBnPhonetic(rootRoman, parse(rootRoman), limit: 1).firstOrNull;
        if (rootBn != null && rootBn.isNotEmpty) {
          final last = rootBn[rootBn.length - 1];
          final endsWithVowelKar = last == 'া' ||
              last == 'ি' ||
              last == 'ী' ||
              last == 'ু' ||
              last == 'ূ' ||
              last == 'ে' ||
              last == 'ো' ||
              last == 'ৈ' ||
              last == 'ৌ';
          if (s.key == 'r' && !endsWithVowelKar) continue;
          if (s.key == 'er' && endsWithVowelKar) {
            return '${rootBn}র';
          }
          if (s.key == 'ay' && last == 'া') {
            return '${rootBn}য়';
          }
          return '$rootBn${s.value}';
        }
      }
    }
    return null;
  }

  /// Rule-based English spelling -> Bangla phonetic transliteration for valid
  /// English words not already in [_englishToBangla].
  String _transliterateEnglishToBangla(String word) {
    var s = word.toLowerCase();
    if (s.length < 4 || !RegExp(r'^[a-z]+$').hasMatch(s)) return '';

    // Common English suffixes
    s = s.replaceAll(RegExp(r'ation$'), 'eshon');
    s = s.replaceAll(RegExp(r'ition$'), 'ishon');
    s = s.replaceAll(RegExp(r'ution$'), 'iushon');
    s = s.replaceAll(RegExp(r'tion$'), 'shon');
    s = s.replaceAllMapped(RegExp(r'([aeiou])sion$'), (m) => '${m.group(1)}jon');
    s = s.replaceAll(RegExp(r'sion$'), 'shon');
    s = s.replaceAll(RegExp(r'ture$'), 'char');
    s = s.replaceAll(RegExp(r'sure$'), 'jar');
    s = s.replaceAll(RegExp(r'(?:cial|tial)$'), 'shal');
    s = s.replaceAll(RegExp(r'(?:cious|tious)$'), 'shas');
    s = s.replaceAll(RegExp(r'ment$'), 'menT');
    s = s.replaceAll(RegExp(r'ness$'), 'nes');
    s = s.replaceAll(RegExp(r'(?:able|ible)$'), 'ebol');
    s = s.replaceAll(RegExp(r'less$'), 'les');

    // Common English digraphs & clusters
    s = s.replaceAll('tch', 'ch');
    s = s.replaceAll('dge', 'j');
    s = s.replaceAll('igh', 'ai');
    s = s.replaceAll('ph', 'f');
    s = s.replaceAll('ck', 'k');
    s = s.replaceAll('qu', 'kw');
    s = s.replaceAll('oo', 'u');
    s = s.replaceAll('ee', 'i');
    s = s.replaceAll('x', 'ks');

    // Soft vs hard 'c'
    s = s.replaceAllMapped(RegExp(r'c([eiy])'), (m) => 's${m.group(1)}');
    s = s.replaceAll('c', 'k');

    // Silent trailing 'e' after a consonant (e.g. update, file, code)
    if (s.length > 3 && s.endsWith('e') && !RegExp(r'[aeiou]e$').hasMatch(s)) {
      s = s.substring(0, s.length - 1);
    }

    // Collapse double consonants before mapping t/d -> retroflex T/D
    s = s.replaceAllMapped(RegExp(r'([bcdfgklmnprstvz])\1'), (m) => m.group(1)!);

    // English 't' and 'd' map to retroflex ট / ড in Bangla loanwords (except th/dh)
    s = s.replaceAllMapped(RegExp(r't(?!h)'), (_) => 'T');
    s = s.replaceAllMapped(RegExp(r'd(?!h)'), (_) => 'D');

    return parse(s);
  }

  List<String> _generatePhoneticVariants(String base) {
    if (base.isEmpty) return const [];
    final Set<String> out = {base};

    // Avro leaves the final inherent vowel implicit (bhalo -> ভাল); Bangla words often
    // spell it with ো (ভালো, কালো) — offer that variant too.
    final lastCh = base[base.length - 1];
    if (RegExp(r'[\u0995-\u09B9\u09DC-\u09DF]').hasMatch(lastCh)) {
      out.add('${base}ো');
    }

    // Strip inherent 'ো' kar (e.g. কোতো -> কত, বোরো -> বর)
    if (base.contains('ো')) {
      out.add(base.replaceAll('ো', ''));
      final lastIdx = base.lastIndexOf('ো');
      if (lastIdx != -1) {
        out.add(base.substring(0, lastIdx) + base.substring(lastIdx + 1));
      }
    }

    // Common Bangla phonetic ambiguities (ত/ট, দ/ড, স/শ/ষ, ন/ণ, র/ড়, জ/য, ই/য়)
    final snapshot = out.toList();
    const swaps = <String, List<String>>{
      'ত': ['ট'],
      'ট': ['ত'],
      'দ': ['ড'],
      'ড': ['দ'],
      'স': ['শ', 'ষ'],
      'শ': ['স', 'ষ'],
      'ন': ['ণ'],
      'র': ['ড়'],
      'ড়': ['র'],
      'জ': ['য'],
      'ই': ['য়'],
    };

    for (final w in snapshot) {
      for (int i = 0; i < w.length; i++) {
        final ch = w[i];
        final alts = swaps[ch];
        if (alts == null) continue;
        for (final alt in alts) {
          out.add('${w.substring(0, i)}$alt${w.substring(i + 1)}');
        }
      }
    }
    return out.toList();
  }

  // ---------------------------------------------------------------------------
  // Avro Phonetic transliteration — faithful port of the official OmicronLab
  // rule engine (jsAvroPhonetic). Data lives in avro_phonetic_data.dart.
  // Examples: ami→আমি, kemon→কেমন, amar sOnar bangla→আমার সোনার বাংলা,
  // rri→ঋ, k``→ক্‌ (Avro rules: o after consonant = inherent vowel, O = ো, etc.)
  // ---------------------------------------------------------------------------
  final Map<String, String> _parseCache = {};

  String parse(String input) {
    if (input.isEmpty) return '';
    final cached = _parseCache[input];
    if (cached != null) return cached;
    final out = _avroParse(input);
    if (_parseCache.length > 400) _parseCache.clear();
    _parseCache[input] = out;
    return out;
  }

  static bool _isVowel(String c) => AvroData.vowel.contains(c.toLowerCase());
  static bool _isConsonant(String c) => AvroData.consonant.contains(c.toLowerCase());
  static bool _isPunctuation(String c) => !(_isVowel(c) || _isConsonant(c));

  static String _fixString(String input) {
    final sb = StringBuffer();
    for (int i = 0; i < input.length; i++) {
      final c = input[i];
      sb.write(AvroData.caseSensitive.contains(c.toLowerCase()) ? c : c.toLowerCase());
    }
    return sb.toString();
  }

  static bool _isExact(String needle, String hay, int start, int end, bool not) {
    final hit = start >= 0 && end < hay.length && hay.substring(start, end) == needle;
    return hit != not;
  }

  static String _avroParse(String input) {
    final fixed = _fixString(input);
    final out = StringBuffer();
    final len = fixed.length;
    for (int cur = 0; cur < len; cur++) {
      final start = cur;
      bool matched = false;
      for (final pattern in AvroData.patterns) {
        final end = cur + pattern.find.length;
        if (end > len || fixed.substring(start, end) != pattern.find) continue;
        final prev = start - 1;
        for (final rule in pattern.rules) {
          bool replace = true;
          for (final m in rule.matches) {
            final chk = m.type == 'suffix' ? end : prev;
            bool ok;
            switch (m.scope) {
              case 'punctuation':
                ok = (chk < 0 && m.type == 'prefix') ||
                    (chk >= len && m.type == 'suffix') ||
                    (chk >= 0 && chk < len && _isPunctuation(fixed[chk]));
                break;
              case 'vowel':
                ok = ((chk >= 0 && m.type == 'prefix') || (chk < len && m.type == 'suffix')) &&
                    chk >= 0 &&
                    chk < len &&
                    _isVowel(fixed[chk]);
                break;
              case 'consonant':
                ok = ((chk >= 0 && m.type == 'prefix') || (chk < len && m.type == 'suffix')) &&
                    chk >= 0 &&
                    chk < len &&
                    _isConsonant(fixed[chk]);
                break;
              case 'exact':
                final int s;
                final int e;
                if (m.type == 'suffix') {
                  s = end;
                  e = end + m.value.length;
                } else {
                  s = start - m.value.length;
                  e = start;
                }
                // _isExact already applies negation.
                if (!_isExact(m.value, fixed, s, e, m.negative)) {
                  replace = false;
                }
                ok = true;
                break;
              default:
                ok = true;
            }
            if (!replace) break;
            if (m.scope != 'exact' && (ok == m.negative)) {
              replace = false;
              break;
            }
          }
          if (replace) {
            out.write(rule.replace);
            cur = end - 1;
            matched = true;
            break;
          }
        }
        if (matched) break;
        out.write(pattern.replace);
        cur = end - 1;
        matched = true;
        break;
      }
      if (!matched) out.write(fixed[cur]);
    }
    return out.toString();
  }
}
