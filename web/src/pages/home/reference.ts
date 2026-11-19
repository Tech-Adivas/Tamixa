/**
 * Reference content for the Tamil literature & culture home page.
 * Dates for early Tamil works are approximate and debated by scholars; the page says so.
 * Verses are quoted only where the wording is well established. Please have a Tamil scholar
 * review any change to this file.
 */

export type Verse = { ta: string; tr: string; en: string; source: string };

export type Work = {
  id: string;
  title: string;
  tamil: string;
  author: string;
  form: string;
  size?: string;
  summary: string;
  highlights?: string[];
  verse?: Verse;
};

export type Collection = {
  id: string;
  title: string;
  tamil: string;
  period: string;
  intro: string;
  accent: [string, string];
  works: Work[];
};

export const COLLECTIONS: Collection[] = [
  {
    id: "grammar",
    title: "Grammar",
    tamil: "இலக்கணம்",
    period: "Early classical period onward",
    intro: "The rule books of the language: letters, words, and the conventions of poetry itself.",
    accent: ["#2A2263", "#5A2DD6"],
    works: [
      {
        id: "tolkappiyam",
        title: "Tolkappiyam",
        tamil: "தொல்காப்பியம்",
        author: "Tolkappiyar",
        form: "Grammar and poetics",
        size: "3 books (adhikarams)",
        summary:
          "The oldest surviving Tamil grammar. Beyond letters and words, it describes how poetry should portray landscapes, love and public life.",
        highlights: [
          "Ezhuthathikaram (letters), Sollathikaram (words), Porulathikaram (subject matter of poetry)",
          "Source of the akam/puram division and the five-landscape (thinai) system",
        ],
      },
      {
        id: "nannul",
        title: "Nannul",
        tamil: "நன்னூல்",
        author: "Pavanandhi Munivar",
        form: "Grammar",
        summary: "A concise 13th-century grammar of letters and words that became the standard textbook for centuries.",
      },
    ],
  },
  {
    id: "ettuthokai",
    title: "The Eight Anthologies",
    tamil: "எட்டுத்தொகை",
    period: "Sangam age · c. 300 BCE – 300 CE",
    intro: "Eight collections of short Sangam poems by hundreds of poets, divided into akam (love) and puram (public life).",
    accent: ["#1F6E8C", "#1F9E9A"],
    works: [
      { id: "natrinai", title: "Natrinai", tamil: "நற்றிணை", author: "Many Sangam poets", form: "Akam (love) poetry", size: "400 poems", summary: "Love poems set in the five landscapes, each 9 to 12 lines long." },
      {
        id: "kurunthogai",
        title: "Kurunthogai",
        tamil: "குறுந்தொகை",
        author: "Many Sangam poets",
        form: "Akam (love) poetry",
        size: "About 400 short poems",
        summary: "Very short love poems of 4 to 8 lines, prized for compressed imagery.",
        verse: {
          ta: "யாயும் ஞாயும் யாரா கியரோ\nஎந்தையும் நுந்தையும் எம்முறைக் கேளிர்",
          tr: "Yaayum gnaayum yaaraa kiyaro / endhaiyum nundhaiyum emmuraik kelir",
          en: "What could my mother be to yours? And how is my father related to yours?",
          source: "Kurunthogai 40 · Sempulappeyalneerar",
        },
      },
      { id: "ainkurunuru", title: "Ainkurunuru", tamil: "ஐங்குறுநூறு", author: "Five poets, one per landscape", form: "Akam (love) poetry", size: "500 short poems", summary: "Arranged as 100 poems for each of the five landscapes." },
      { id: "pathitrupathu", title: "Pathitrupathu", tamil: "பதிற்றுப்பத்து", author: "Several poets", form: "Puram (public) poetry", size: "Ten decads (eight survive)", summary: "Poems in praise of the Chera kings, arranged in groups of ten." },
      { id: "paripadal", title: "Paripadal", tamil: "பரிபாடல்", author: "Several poets", form: "Songs", size: "22 complete poems survive", summary: "Musical songs to Murugan and Thirumal and on the Vaigai river; the only anthology composed in the paripadal metre." },
      { id: "kalithogai", title: "Kalithogai", tamil: "கலித்தொகை", author: "Several poets", form: "Akam (love) poetry", size: "150 poems", summary: "Love poems in the dramatic kali metre, often with dialogue." },
      { id: "akananuru", title: "Akananuru", tamil: "அகநானூறு", author: "Many Sangam poets", form: "Akam (love) poetry", size: "400 poems", summary: "Longer love poems, 13 to 31 lines, rich in historical and landscape detail." },
      {
        id: "purananuru",
        title: "Purananuru",
        tamil: "புறநானூறு",
        author: "Many Sangam poets",
        form: "Puram (public) poetry",
        size: "400 poems",
        summary: "Poems on kings, war, generosity, grief and ethics: a primary source for early Tamil history.",
        verse: {
          ta: "யாதும் ஊரே யாவரும் கேளிர்\nதீதும் நன்றும் பிறர்தர வாரா",
          tr: "Yaadhum oore yaavarum kelir / theedhum nandrum pirar thara vaaraa",
          en: "Every town is our town; everyone is our kin. Good and bad do not come from others.",
          source: "Purananuru 192 · Kaniyan Poongundranar",
        },
      },
    ],
  },
  {
    id: "pathuppattu",
    title: "The Ten Idylls",
    tamil: "பத்துப்பாட்டு",
    period: "Sangam age · c. 300 BCE – 300 CE",
    intro: "Ten long Sangam poems, several of them 'guide poems' (arruppadai) directing fellow bards to a generous patron.",
    accent: ["#7A3E9D", "#B0548C"],
    works: [
      { id: "thirumurugatruppadai", title: "Thirumurugatruppadai", tamil: "திருமுருகாற்றுப்படை", author: "Nakkirar", form: "Guide poem (devotional)", summary: "Guides devotees to Murugan, describing his sacred sites." },
      { id: "porunaratruppadai", title: "Porunaratruppadai", tamil: "பொருநராற்றுப்படை", author: "Mudathama Kanniyar", form: "Guide poem", summary: "Guides a bard to the Chola king Karikalan." },
      { id: "sirupanatruppadai", title: "Sirupanatruppadai", tamil: "சிறுபாணாற்றுப்படை", author: "Nallur Nattathanar", form: "Guide poem", summary: "Guides a minstrel to the chieftain Nalliyakodan." },
      { id: "perumpanatruppadai", title: "Perumpanatruppadai", tamil: "பெரும்பாணாற்றுப்படை", author: "Kadiyalur Uruthirankannanar", form: "Guide poem", summary: "Guides a bard to Thondaiman Ilanthiraiyan of Kanchi." },
      { id: "mullaippattu", title: "Mullaippattu", tamil: "முல்லைப்பாட்டு", author: "Napputhanar", form: "Akam (love) poem", summary: "A wife waits for her husband's return from war, in the mullai landscape." },
      { id: "maduraikkanchi", title: "Maduraikkanchi", tamil: "மதுரைக்காஞ்சி", author: "Mangudi Maruthanar", form: "Puram poem", size: "782 lines", summary: "The longest of the idylls: a day and night in ancient Madurai, addressed to the Pandya king Nedunchezhiyan." },
      { id: "nedunalvadai", title: "Nedunalvadai", tamil: "நெடுநல்வாடை", author: "Nakkirar", form: "Akam and puram", summary: "A long, cold north wind; a queen longing for her king away at war." },
      { id: "kurinjippattu", title: "Kurinjippattu", tamil: "குறிஞ்சிப்பாட்டு", author: "Kapilar", form: "Akam (love) poem", summary: "Set in the hills; famous for naming 99 flowers in one passage." },
      { id: "pattinappalai", title: "Pattinappalai", tamil: "பட்டினப்பாலை", author: "Kadiyalur Uruthirankannanar", form: "Akam (love) poem", summary: "Describes the port city of Puhar (Kaveripoompattinam) under Karikalan." },
      { id: "malaipadukadam", title: "Malaipadukadam", tamil: "மலைபடுகடாம்", author: "Perunkousikanar", form: "Guide poem", summary: "Guides musicians across the hills to the chieftain Nannan." },
    ],
  },
  {
    id: "kilkanakku",
    title: "The Eighteen Minor Works",
    tamil: "பதினெண்கீழ்க்கணக்கு",
    period: "Post-Sangam · c. 300 – 600 CE",
    intro: "Eighteen shorter works, mostly on ethics and conduct, including the Thirukkural.",
    accent: ["#8C5A1E", "#D4A440"],
    works: [
      {
        id: "thirukkural",
        title: "Thirukkural",
        tamil: "திருக்குறள்",
        author: "Thiruvalluvar",
        form: "Ethics in couplets",
        size: "1,330 couplets in 133 chapters",
        summary: "The most widely read Tamil work: two-line couplets on virtue, wealth and love, translated into many languages.",
        highlights: ["Three books: Aram (virtue), Porul (wealth and polity), Inbam (love)", "Each chapter has exactly 10 couplets"],
        verse: {
          ta: "அகர முதல எழுத்தெல்லாம் ஆதி\nபகவன் முதற்றே உலகு",
          tr: "Agara mudhala ezhuthellaam aadhi / bagavan mudhatre ulagu",
          en: "As the letter A is first of all letters, so the Primal Being is first of the world.",
          source: "Thirukkural 1",
        },
      },
      { id: "naladiyar", title: "Naladiyar", tamil: "நாலடியார்", author: "Jain monks", form: "Ethics", size: "400 quatrains", summary: "Four-line verses on conduct, often paired with the Kural in esteem." },
      { id: "nanmanikkadigai", title: "Nanmanikkadigai", tamil: "நான்மணிக்கடிகை", author: "Vilambi Naganar", form: "Ethics", summary: "Each verse strings four 'gems' of advice." },
      { id: "inna-narpathu", title: "Inna Narpathu", tamil: "இன்னா நாற்பது", author: "Kapilar", form: "Ethics", size: "40 verses", summary: "Forty verses on things that bring sorrow." },
      { id: "iniyavai-narpathu", title: "Iniyavai Narpathu", tamil: "இனியவை நாற்பது", author: "Poothanchendanar", form: "Ethics", size: "40 verses", summary: "Forty verses on things that bring joy." },
      { id: "kar-narpathu", title: "Kar Narpathu", tamil: "கார் நாற்பது", author: "Kannankoothanar", form: "Akam (love)", size: "40 verses", summary: "Love poems set in the rainy season." },
      { id: "kalavazhi-narpathu", title: "Kalavazhi Narpathu", tamil: "களவழி நாற்பது", author: "Poigaiyar", form: "Puram (war)", size: "40 verses", summary: "Describes the battlefield of the Chola king Senganan." },
      { id: "ainthinai-aimbathu", title: "Ainthinai Aimbathu", tamil: "ஐந்திணை ஐம்பது", author: "Maran Poraiyanar", form: "Akam (love)", size: "50 verses", summary: "Ten love poems for each of the five landscapes." },
      { id: "ainthinai-ezhupathu", title: "Ainthinai Ezhupathu", tamil: "ஐந்திணை எழுபது", author: "Moovathiyar", form: "Akam (love)", size: "70 verses", summary: "Fourteen love poems for each landscape." },
      { id: "thinaimozhi-aimbathu", title: "Thinaimozhi Aimbathu", tamil: "திணைமொழி ஐம்பது", author: "Kannan Chendanar", form: "Akam (love)", size: "50 verses", summary: "Love poems arranged by landscape." },
      { id: "thinaimalai", title: "Thinaimalai Nootraimbathu", tamil: "திணைமாலை நூற்றைம்பது", author: "Kanimethaviyar", form: "Akam (love)", size: "150 verses", summary: "A garland of love poems across the five landscapes." },
      { id: "thirikadugam", title: "Thirikadugam", tamil: "திரிகடுகம்", author: "Nallathanar", form: "Ethics", summary: "Named after a medicine of three spices: each verse gives three remedies for life." },
      { id: "acharakkovai", title: "Acharakkovai", tamil: "ஆசாரக்கோவை", author: "Peruvayil Mulliyar", form: "Conduct", summary: "Rules of daily conduct and etiquette." },
      { id: "pazhamozhi", title: "Pazhamozhi Nanooru", tamil: "பழமொழி நானூறு", author: "Munrurai Araiyanar", form: "Ethics", size: "400 verses", summary: "Each verse ends with a traditional proverb." },
      { id: "sirupanchamoolam", title: "Sirupanchamoolam", tamil: "சிறுபஞ்சமூலம்", author: "Kariyasan", form: "Ethics", summary: "Named after a five-root medicine: five teachings per verse." },
      { id: "muthumozhikkanchi", title: "Muthumozhikkanchi", tamil: "முதுமொழிக்காஞ்சி", author: "Koodalur Kilar", form: "Ethics", summary: "Ten decads of short wisdom sayings." },
      { id: "elathi", title: "Elathi", tamil: "ஏலாதி", author: "Kanimethaviyar", form: "Ethics", summary: "Named after a cardamom-based medicine: six teachings per verse." },
      { id: "kainnilai", title: "Kainnilai", tamil: "கைந்நிலை", author: "Pullankadanar", form: "Akam (love)", summary: "Love poems on the five landscapes. Some lists give Innilai in its place." },
    ],
  },
  {
    id: "epics",
    title: "The Five Great Epics",
    tamil: "ஐம்பெருங்காப்பியங்கள்",
    period: "c. 2nd – 10th century CE (dates debated)",
    intro: "Long narrative poems. Two survive complete with their companion; two exist only in fragments.",
    accent: ["#9C2F2F", "#E0752D"],
    works: [
      {
        id: "silappathikaram",
        title: "Silappathikaram",
        tamil: "சிலப்பதிகாரம்",
        author: "Ilango Adigal",
        form: "Epic",
        size: "3 books (kandams)",
        summary:
          "The 'Epic of the Anklet': Kannagi and Kovalan's journey from Puhar to Madurai and Kannagi's demand for justice from the Pandya king. Rich in detail on music, dance and city life.",
        highlights: ["Puhar Kandam, Madurai Kandam, Vanji Kandam", "Traditionally attributed to a Chera prince who became an ascetic"],
        verse: {
          ta: "திங்களைப் போற்றுதும் திங்களைப் போற்றுதும்",
          tr: "Thingalai potrudhum thingalai potrudhum",
          en: "We praise the moon, we praise the moon.",
          source: "Silappathikaram · opening invocation",
        },
      },
      {
        id: "manimekalai",
        title: "Manimekalai",
        tamil: "மணிமேகலை",
        author: "Seethalai Saathanar",
        form: "Buddhist epic",
        size: "30 cantos",
        summary: "Sequel to Silappathikaram. Manimekalai, daughter of Kovalan and Madhavi, receives the inexhaustible bowl Amudhasurabhi and feeds the hungry.",
      },
      { id: "civaka-cintamani", title: "Civaka Cintamani", tamil: "சீவக சிந்தாமணி", author: "Thiruthakka Thevar", form: "Jain epic", size: "13 books (ilambakams)", summary: "The adventures of the prince Civakan, celebrated for its polished verse." },
      { id: "valayapathi", title: "Valayapathi", tamil: "வளையாபதி", author: "Unknown", form: "Jain epic", summary: "Known only from quoted fragments." },
      { id: "kundalakesi", title: "Kundalakesi", tamil: "குண்டலகேசி", author: "Nathakuthanar", form: "Buddhist epic", summary: "Known only from fragments; tells of a woman who became a Buddhist debater." },
    ],
  },
  {
    id: "minor-epics",
    title: "The Five Minor Epics",
    tamil: "ஐஞ்சிறுங்காப்பியங்கள்",
    period: "Medieval period",
    intro: "Five shorter narrative poems, all from the Jain tradition.",
    accent: ["#3E6B3A", "#7FB069"],
    works: [
      { id: "yasodhara", title: "Yasodhara Kaviyam", tamil: "யசோதர காவியம்", author: "Unknown", form: "Jain narrative", summary: "A tale of a king's many rebirths, teaching non-violence." },
      { id: "choodamani", title: "Choodamani", tamil: "சூளாமணி", author: "Tholamozhi Thevar", form: "Jain narrative", summary: "The story of the prince Thivittan, admired for its polished style." },
      { id: "udayana", title: "Udayana Kumara Kaviyam", tamil: "உதயண குமார காவியம்", author: "Unknown", form: "Jain narrative", summary: "The life of King Udayana of Vatsa." },
      { id: "nagakumara", title: "Nagakumara Kaviyam", tamil: "நாககுமார காவியம்", author: "Unknown", form: "Jain narrative", summary: "The life of Prince Nagakumara." },
      { id: "neelakesi", title: "Neelakesi", tamil: "நீலகேசி", author: "Unknown", form: "Jain philosophical poem", summary: "A debate poem defending Jain thought, written in reply to Kundalakesi." },
    ],
  },
  {
    id: "bhakti",
    title: "Devotional Literature",
    tamil: "பக்தி இலக்கியம்",
    period: "Bhakti era · c. 6th – 12th century",
    intro: "Hymns of the Shaiva Nayanmars and Vaishnava Alvars, and the great devotional narratives that followed.",
    accent: ["#5A2DD6", "#C55AA0"],
    works: [
      {
        id: "thevaram",
        title: "Thevaram",
        tamil: "தேவாரம்",
        author: "Appar, Sambandar, Sundarar",
        form: "Shaiva hymns",
        size: "First seven books of the Thirumurai",
        summary: "Hymns to Shiva sung at temples across Tamil Nadu; still sung in temple worship today.",
        verse: { ta: "தோடுடைய செவியன்", tr: "Thodudaiya seviyan", en: "He who wears an earring…", source: "Thevaram · opening of Sambandar's first hymn" },
      },
      {
        id: "thiruvasagam",
        title: "Thiruvasagam",
        tamil: "திருவாசகம்",
        author: "Manikkavasagar",
        form: "Shaiva hymns",
        size: "Eighth book of the Thirumurai",
        summary: "Intensely personal devotional poetry, famous for its emotional depth.",
        verse: { ta: "நமச்சிவாய வாழ்க நாதன்தாள் வாழ்க", tr: "Namachivaaya vaazhga naadhan thaal vaazhga", en: "Hail Namasivaya! Hail the feet of the Lord!", source: "Thiruvasagam · Sivapuranam" },
      },
      { id: "thirumanthiram", title: "Thirumanthiram", tamil: "திருமந்திரம்", author: "Thirumoolar", form: "Philosophy and yoga", size: "About 3,000 verses", summary: "Mystical and philosophical verse; the tenth book of the Thirumurai." },
      { id: "periya-puranam", title: "Periya Puranam", tamil: "பெரிய புராணம்", author: "Sekkizhar", form: "Devotional narrative", summary: "Lives of the 63 Nayanmar saints; the twelfth book of the Thirumurai (12th century)." },
      { id: "divya-prabandham", title: "Naalayira Divya Prabandham", tamil: "நாலாயிர திவ்வியப் பிரபந்தம்", author: "The 12 Alvars", form: "Vaishnava hymns", size: "About 4,000 verses", summary: "Hymns to Vishnu, compiled by Nathamuni." },
      {
        id: "thiruppavai",
        title: "Thiruppavai",
        tamil: "திருப்பாவை",
        author: "Andal",
        form: "Vaishnava hymns",
        size: "30 verses",
        summary: "Sung across the Tamil world during the month of Margazhi.",
        verse: { ta: "மார்கழித் திங்கள் மதிநிறைந்த நன்னாளால்", tr: "Maargazhith thingal madhi niraindha nannaalaal", en: "In the month of Margazhi, on this fine day of the full moon…", source: "Thiruppavai 1" },
      },
      { id: "kamba-ramayanam", title: "Kamba Ramayanam", tamil: "கம்பராமாயணம்", author: "Kambar", form: "Epic", summary: "The Ramayana retold in Tamil in the 12th century; a peak of Tamil poetic craft." },
    ],
  },
  {
    id: "wisdom",
    title: "Wisdom & Modern Classics",
    tamil: "நீதி நூல்களும் நவீன இலக்கியமும்",
    period: "Medieval to modern",
    intro: "Short moral verse long taught to children, and the poets who shaped modern Tamil.",
    accent: ["#1F9E9A", "#2A2263"],
    works: [
      {
        id: "aathichoodi",
        title: "Aathichoodi",
        tamil: "ஆத்திசூடி",
        author: "Avvaiyar (medieval)",
        form: "Moral maxims",
        size: "109 one-line maxims",
        summary: "Alphabet-ordered one-line lessons; often a child's first Tamil text.",
        verse: { ta: "அறம் செய விரும்பு", tr: "Aram seya virumbu", en: "Love doing good.", source: "Aathichoodi 1" },
      },
      {
        id: "kondrai-vendhan",
        title: "Kondrai Vendhan",
        tamil: "கொன்றை வேந்தன்",
        author: "Avvaiyar (medieval)",
        form: "Moral maxims",
        size: "91 maxims",
        summary: "A second alphabet-ordered set of maxims, named after its opening prayer.",
        verse: { ta: "அன்னையும் பிதாவும் முன்னறி தெய்வம்", tr: "Annaiyum pidhaavum munnari dheivam", en: "Mother and father are the first gods we know.", source: "Kondrai Vendhan 1" },
      },
      { id: "moodhurai", title: "Moodhurai", tamil: "மூதுரை", author: "Avvaiyar (medieval)", form: "Moral verse", summary: "Short quatrains of practical wisdom." },
      { id: "nalvazhi", title: "Nalvazhi", tamil: "நல்வழி", author: "Avvaiyar (medieval)", form: "Moral verse", summary: "Verses on the good path in life." },
      {
        id: "bharathiyar",
        title: "Poems of Bharathiyar",
        tamil: "பாரதியார் கவிதைகள்",
        author: "Subramania Bharathi (1882–1921)",
        form: "Modern poetry",
        summary: "Poems of freedom, women's equality and love of Tamil, including Panchali Sabatham and Kuyil Pattu.",
        verse: {
          ta: "யாமறிந்த மொழிகளிலே தமிழ்மொழி போல்\nஇனிதாவது எங்கும் காணோம்",
          tr: "Yaamarindha mozhigalile thamizhmozhi pol / inidhaavadhu engum kaanom",
          en: "Of all the languages we know, we have found none as sweet as Tamil.",
          source: "Bharathiyar",
        },
      },
    ],
  },
];

export type Era = { id: string; name: string; tamil: string; span: string; note: string; works: string[] };

export const ERAS: Era[] = [
  { id: "sangam", name: "Sangam age", tamil: "சங்க காலம்", span: "c. 300 BCE – 300 CE", note: "Short lyric poetry of love and public life; the Eight Anthologies and Ten Idylls.", works: ["Purananuru", "Kurunthogai", "Ten Idylls"] },
  { id: "post-sangam", name: "Age of ethics", tamil: "சங்கம் மருவிய காலம்", span: "c. 300 – 600 CE", note: "The Eighteen Minor Works, led by the Thirukkural and Naladiyar.", works: ["Thirukkural", "Naladiyar"] },
  { id: "epics", name: "Age of epics", tamil: "காப்பிய காலம்", span: "c. 2nd – 10th century", note: "Silappathikaram, Manimekalai and the Jain and Buddhist epics (dates debated).", works: ["Silappathikaram", "Manimekalai", "Civaka Cintamani"] },
  { id: "bhakti", name: "Bhakti era", tamil: "பக்தி காலம்", span: "c. 6th – 9th century", note: "Hymns of the Nayanmars and Alvars sung across temple towns.", works: ["Thevaram", "Thiruvasagam", "Divya Prabandham"] },
  { id: "chola", name: "Chola classical age", tamil: "சோழர் காலம்", span: "c. 9th – 13th century", note: "Monumental works under Chola patronage, and the Nannul grammar.", works: ["Kamba Ramayanam", "Periya Puranam", "Nannul"] },
  { id: "medieval", name: "Later medieval", tamil: "இடைக்காலம்", span: "c. 14th – 18th century", note: "Devotional poetry such as Arunagirinathar's Thiruppugazh, and commentaries on the classics.", works: ["Thiruppugazh"] },
  { id: "modern", name: "Modern renaissance", tamil: "மறுமலர்ச்சிக் காலம்", span: "19th century – today", note: "Palm-leaf manuscripts are printed, Bharathiyar transforms poetry, and Tamil is declared a classical language (2004).", works: ["Bharathiyar", "Bharathidasan"] },
];

export type Thinai = { id: string; name: string; tamil: string; land: string; mood: string; deity: string; flower: string; life: string; colors: [string, string] };

/** The five landscapes of akam poetry, as set out in the Tolkappiyam. */
export const THINAI: Thinai[] = [
  { id: "kurinji", name: "Kurinji", tamil: "குறிஞ்சி", land: "Mountains", mood: "Lovers' union", deity: "Murugan (Seyon)", flower: "Kurinji", life: "Hill people gathering honey and growing millet", colors: ["#5A2DD6", "#6ACDFF"] },
  { id: "mullai", name: "Mullai", tamil: "முல்லை", land: "Forests and pastures", mood: "Patient waiting", deity: "Thirumal (Mayon)", flower: "Mullai (jasmine)", life: "Herders tending cattle", colors: ["#1F9E5B", "#7FD69B"] },
  { id: "marutham", name: "Marutham", tamil: "மருதம்", land: "Farmlands by rivers", mood: "Lovers' quarrel", deity: "Vendhan (Indra)", flower: "Marutham", life: "Farmers growing rice", colors: ["#C9A227", "#7CCF5A"] },
  { id: "neithal", name: "Neithal", tamil: "நெய்தல்", land: "Seashore", mood: "Anxious longing", deity: "Varunan", flower: "Neithal (water lily)", life: "Fishing and salt-making", colors: ["#1F6FD0", "#6ACDFF"] },
  { id: "paalai", name: "Paalai", tamil: "பாலை", land: "Parched wasteland", mood: "Separation", deity: "Kotravai", flower: "Paalai", life: "Travellers crossing dry paths", colors: ["#D9640F", "#F2C14E"] },
];

export type CultureTopic = { id: string; title: string; tamil: string; items: { name: string; tamil: string; text: string }[] };

export const CULTURE: CultureTopic[] = [
  {
    id: "arts",
    title: "Performing arts",
    tamil: "கலைகள்",
    items: [
      { name: "Bharatanatyam", tamil: "பரதநாட்டியம்", text: "Classical dance of Tamil Nadu, with roots in temple performance traditions." },
      { name: "Carnatic music", tamil: "கர்நாடக இசை", text: "South Indian classical music, closely tied to Tamil devotional song and the ancient pann (melodic mode) system." },
      { name: "Therukoothu", tamil: "தெருக்கூத்து", text: "Night-long open-air folk theatre, often retelling epic stories." },
      { name: "Silambam", tamil: "சிலம்பம்", text: "A traditional martial art using a long bamboo staff." },
    ],
  },
  {
    id: "architecture",
    title: "Temple architecture",
    tamil: "கோயில் கட்டடக்கலை",
    items: [
      { name: "Gopuram", tamil: "கோபுரம்", text: "The towering, sculpted gateway of a Dravidian-style temple." },
      { name: "Vimanam", tamil: "விமானம்", text: "The tower rising above the inner sanctum." },
      { name: "Brihadisvara Temple, Thanjavur", tamil: "தஞ்சைப் பெரிய கோயில்", text: "Built by Rajaraja Chola I and completed around 1010 CE; part of the UNESCO World Heritage 'Great Living Chola Temples'." },
      { name: "Mamallapuram monuments", tamil: "மாமல்லபுரம்", text: "Pallava-era rock-cut temples and the Shore Temple; a UNESCO World Heritage Site." },
    ],
  },
  {
    id: "festivals",
    title: "Festivals",
    tamil: "திருவிழாக்கள்",
    items: [
      { name: "Pongal", tamil: "பொங்கல்", text: "Harvest festival in the month of Thai (mid-January), thanking the sun and cattle." },
      { name: "Puthandu", tamil: "புத்தாண்டு", text: "Tamil New Year on the first day of Chithirai (mid-April)." },
      { name: "Karthigai Deepam", tamil: "கார்த்திகை தீபம்", text: "Festival of lamps, when rows of clay lamps glow at every doorway." },
      { name: "Aadi Perukku", tamil: "ஆடிப்பெருக்கு", text: "Celebrates rivers on the 18th day of Aadi, as monsoon waters rise." },
    ],
  },
  {
    id: "instruments",
    title: "Instruments",
    tamil: "இசைக்கருவிகள்",
    items: [
      { name: "Yazh", tamil: "யாழ்", text: "An ancient harp-like string instrument often described in Sangam poems." },
      { name: "Parai", tamil: "பறை", text: "A frame drum played with two sticks; one of the oldest Tamil instruments." },
      { name: "Nadaswaram", tamil: "நாதஸ்வரம்", text: "A long double-reed wind instrument heard at temples and weddings." },
      { name: "Thavil", tamil: "தவில்", text: "A barrel drum that traditionally accompanies the nadaswaram." },
    ],
  },
  {
    id: "traditions",
    title: "Everyday traditions",
    tamil: "மரபுகள்",
    items: [
      { name: "Kolam", tamil: "கோலம்", text: "Patterns drawn around dots with rice flour at the doorstep each morning." },
      { name: "Palm-leaf manuscripts", tamil: "ஓலைச்சுவடி", text: "For centuries Tamil texts were inscribed on dried palm leaves with an iron stylus." },
      { name: "Banana-leaf meal", tamil: "வாழை இலை விருந்து", text: "A traditional feast served on a banana leaf in a set order of dishes." },
      { name: "Agal vilakku", tamil: "அகல் விளக்கு", text: "Small clay oil lamps lit for festivals and daily worship." },
    ],
  },
];

export const VOWELS = ["அ", "ஆ", "இ", "ஈ", "உ", "ஊ", "எ", "ஏ", "ஐ", "ஒ", "ஓ", "ஔ"];
export const CONSONANTS = ["க்", "ங்", "ச்", "ஞ்", "ட்", "ண்", "த்", "ந்", "ப்", "ம்", "ய்", "ர்", "ல்", "வ்", "ழ்", "ள்", "ற்", "ன்"];
export const AYTHAM = "ஃ";

export const FACTS = [
  { value: "2,000+", label: "years of continuous literature" },
  { value: "247", label: "letters in the Tamil alphabet" },
  { value: "1,330", label: "couplets in the Thirukkural" },
  { value: "2004", label: "declared a classical language of India" },
];
