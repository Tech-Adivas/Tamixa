/**
 * Home page content. Verses are quoted from well-known editions of the works named.
 * Story narrations are simplified retellings for children (not quotations) and are labelled as such.
 * Please have a Tamil reviewer approve any change to this file.
 */

export type Verse = { ta: string; tr: string; en: string };

export type Treasure = {
  id: string;
  title: string;
  tamil: string;
  author: string;
  era: string;
  kind: "Verses" | "Epic" | "Poems";
  theme: { from: string; to: string; ink: string; accent: string };
  blurb: string;
  about: string;
  verseLabel: string;
  verse: Verse[];
};

export const TREASURES: Treasure[] = [
  {
    id: "aathichoodi",
    title: "Aathichoodi",
    tamil: "ஆத்திசூடி",
    author: "Avvaiyar",
    era: "Medieval Tamil classic",
    kind: "Verses",
    theme: { from: "#FFD447", to: "#FF69AC", ink: "#5b1a3a", accent: "#fff3b0" },
    blurb: "One tiny lesson for every letter of the Tamil alphabet.",
    about: "Avvaiyar's short lines follow the order of the Tamil letters, so children learn the alphabet and good habits together.",
    verseLabel: "Line 1",
    verse: [{ ta: "அறம் செய விரும்பு", tr: "Aram seya virumbu", en: "Love doing good." }],
  },
  {
    id: "thirukkural",
    title: "Thirukkural",
    tamil: "திருக்குறள்",
    author: "Thiruvalluvar",
    era: "Classical Tamil",
    kind: "Verses",
    theme: { from: "#6ACDFF", to: "#2346a8", ink: "#0d1f4d", accent: "#FFD447" },
    blurb: "1,330 two-line couplets of wisdom about kindness, learning and life.",
    about: "Each kural has just seven words across two lines. This one, from the chapter on learning, says letters and numbers are like eyes.",
    verseLabel: "Kural 392",
    verse: [
      { ta: "எண்ணென்ப ஏனை எழுத்தென்ப இவ்விரண்டும்", tr: "Ennenba enai ezhuthenba ivvirandum", en: "Numbers and letters, these two," },
      { ta: "கண்ணென்ப வாழும் உயிர்க்கு", tr: "Kannenba vaazhum uyirkku", en: "are the two eyes of every living being." },
    ],
  },
  {
    id: "kondrai-vendhan",
    title: "Kondrai Vendhan",
    tamil: "கொன்றை வேந்தன்",
    author: "Avvaiyar",
    era: "Medieval Tamil classic",
    kind: "Verses",
    theme: { from: "#FFE66D", to: "#62D99B", ink: "#173d2f", accent: "#fffbe0" },
    blurb: "Sing-song wisdom lines that little ones love to repeat.",
    about: "Named after the golden kondrai flower in its opening prayer, this is another alphabet-ordered set of lessons by Avvaiyar.",
    verseLabel: "Line 1",
    verse: [{ ta: "அன்னையும் பிதாவும் முன்னறி தெய்வம்", tr: "Annaiyum pidhaavum munnari dheivam", en: "Mother and father are the first gods we know." }],
  },
  {
    id: "purananuru",
    title: "Purananuru",
    tamil: "புறநானூறு",
    author: "Kaniyan Poongundranar (poem 192)",
    era: "Sangam literature",
    kind: "Poems",
    theme: { from: "#62D99B", to: "#1f8a8a", ink: "#08302e", accent: "#FFD447" },
    blurb: "Sangam poems about brave kings, generous hearts and the wide world.",
    about: "Purananuru is a collection of 400 Sangam poems. Poem 192 is one of the most loved lines in all of Tamil.",
    verseLabel: "Poem 192",
    verse: [
      { ta: "யாதும் ஊரே யாவரும் கேளிர்", tr: "Yaadhum oore yaavarum kelir", en: "Every town is our town; everyone is our kin." },
      { ta: "தீதும் நன்றும் பிறர்தர வாரா", tr: "Theedhum nandrum pirar thara vaaraa", en: "Good and bad do not come from others." },
    ],
  },
  {
    id: "silappathikaram",
    title: "Silappathikaram",
    tamil: "சிலப்பதிகாரம்",
    author: "Ilango Adigal",
    era: "One of the Five Great Epics",
    kind: "Epic",
    theme: { from: "#FF934A", to: "#ff5a5f", ink: "#4a1406", accent: "#FFD447" },
    blurb: "Brave Kannagi, a famous anklet and a fight for justice.",
    about: "The 'Epic of the Anklet' travels from Poompuhar to Madurai. It opens by praising the moon, the sun and the rain.",
    verseLabel: "Opening line",
    verse: [{ ta: "திங்களைப் போற்றுதும் திங்களைப் போற்றுதும்", tr: "Thingalai potrudhum thingalai potrudhum", en: "We praise the moon, we praise the moon." }],
  },
  {
    id: "manimekalai",
    title: "Manimekalai",
    tamil: "மணிமேகலை",
    author: "Seethalai Saathanar",
    era: "One of the Five Great Epics",
    kind: "Epic",
    theme: { from: "#7138DB", to: "#2fd3c6", ink: "#1d0f4a", accent: "#C7A7FF" },
    blurb: "A kind girl and a magic bowl that never runs empty.",
    about: "The sequel to Silappathikaram. Manimekalai receives the Amudhasurabhi bowl and uses it to feed the hungry.",
    verseLabel: "Key idea",
    verse: [{ ta: "அமுதசுரபி", tr: "Amudhasurabhi", en: "The magic bowl that never runs empty, a story about sharing." }],
  },
];

export type StoryScene = { ta: string; en: string };

export type Story = {
  id: string;
  title: string;
  tamil: string;
  source: string;
  setting: "city" | "island" | "forest";
  palette: { sky: string; ground: string; glow: string };
  scenes: StoryScene[];
  moral: StoryScene;
};

export const STORIES: Story[] = [
  {
    id: "kannagi",
    title: "Kannagi and the Anklet",
    tamil: "கண்ணகியின் சிலம்பு",
    source: "Retold from Silappathikaram by Ilango Adigal",
    setting: "city",
    palette: { sky: "#ffb37a", ground: "#c2410c", glow: "#FFD447" },
    scenes: [
      { ta: "பூம்புகார் நகரில் கண்ணகியும் கோவலனும் வாழ்ந்தனர்.", en: "In the city of Poompuhar lived Kannagi and Kovalan." },
      { ta: "புதிய வாழ்க்கை தொடங்க அவர்கள் மதுரைக்குச் சென்றனர்.", en: "They travelled to Madurai to start a new life." },
      { ta: "கண்ணகியின் சிலம்பை விற்க கோவலன் கடைவீதிக்குச் சென்றான்.", en: "Kovalan went to the market to sell one of Kannagi's anklets." },
      { ta: "ஒரு பொற்கொல்லன் பொய் சொன்னதால், அரசன் சரியாக விசாரிக்காமல் கோவலனைத் தண்டித்தான்.", en: "Because a goldsmith told a lie, the king punished Kovalan without checking the truth." },
      { ta: "கண்ணகி அரசவைக்குச் சென்று தன் சிலம்பை உடைத்தாள். அதில் மாணிக்கக் கற்கள் இருந்தன.", en: "Kannagi went to the royal court and broke open her anklet. It was full of rubies." },
      { ta: "அரசியின் சிலம்பில் முத்துக்கள் இருந்தன. கோவலன் குற்றமற்றவன் என்று எல்லோருக்கும் புரிந்தது.", en: "The queen's anklet held pearls. Everyone understood that Kovalan was innocent." },
    ],
    moral: { ta: "உண்மையை அறிந்த பிறகே தீர்ப்பு சொல்ல வேண்டும்.", en: "Always find out the truth before you judge." },
  },
  {
    id: "amudhasurabhi",
    title: "Manimekalai's Magic Bowl",
    tamil: "மணிமேகலையின் அமுதசுரபி",
    source: "Retold from Manimekalai by Seethalai Saathanar",
    setting: "island",
    palette: { sky: "#9fd8ff", ground: "#2fb7a8", glow: "#C7A7FF" },
    scenes: [
      { ta: "மணிமேகலை அன்பும் கருணையும் நிறைந்த ஒரு பெண்.", en: "Manimekalai was a girl full of love and kindness." },
      { ta: "மணிமேகலா தெய்வம் அவளை மணிபல்லவத் தீவுக்கு அழைத்துச் சென்றது.", en: "The goddess Manimekala carried her to the island of Manipallavam." },
      { ta: "அங்கே அவளுக்கு அமுதசுரபி என்ற அதிசயப் பாத்திரம் கிடைத்தது.", en: "There she received a wonderful bowl called Amudhasurabhi." },
      { ta: "அந்தப் பாத்திரத்தில் உணவு ஒருபோதும் தீராது.", en: "The food in that bowl never runs out." },
      { ta: "பசித்தவர்கள் அனைவருக்கும் மணிமேகலை அன்புடன் உணவு அளித்தாள்.", en: "Manimekalai lovingly fed everyone who was hungry." },
    ],
    moral: { ta: "பகிர்ந்து உண்பதே பெரிய மகிழ்ச்சி.", en: "Sharing is the greatest joy." },
  },
  {
    id: "suttapazham",
    title: "Avvaiyar and the Jamun Fruit",
    tamil: "சுட்ட பழம்",
    source: "A traditional tale about the poet Avvaiyar (folk legend)",
    setting: "forest",
    palette: { sky: "#b7f5d8", ground: "#3f9d4a", glow: "#7138DB" },
    scenes: [
      { ta: "ஒரு நாள் ஔவையார் வெயிலில் நடந்து களைத்துப் போனார்.", en: "One day, the poet Avvaiyar grew tired walking in the hot sun." },
      { ta: "அவர் ஒரு நாவல் மரத்தின் நிழலில் அமர்ந்தார்.", en: "She sat down in the shade of a jamun (naaval) tree." },
      { ta: "மரத்தின் மேலே இருந்த ஒரு சிறுவன், பாட்டி, சுட்ட பழம் வேண்டுமா, சுடாத பழம் வேண்டுமா என்று கேட்டான்.", en: "A boy up in the tree asked, \"Grandma, do you want hot fruit, or fruit that is not hot?\"" },
      { ta: "ஔவையார் சுட்ட பழம் கேட்டார். சிறுவன் கிளையை உலுக்கினான். பழங்கள் மணலில் விழுந்தன.", en: "Avvaiyar asked for hot fruit. The boy shook a branch, and the fruits fell onto the sand." },
      { ta: "ஔவையார் பழத்தில் இருந்த மணலை ஊதினார். பாட்டி, பழம் சுடுகிறதா என்று சிறுவன் சிரித்தான்.", en: "Avvaiyar blew the sand off the fruit. The boy laughed, \"Grandma, is the fruit hot?\"" },
      { ta: "அந்தச் சிறுவன் முருகப் பெருமான் என்று ஔவையார் அறிந்து மகிழ்ந்தார்.", en: "Avvaiyar realised the boy was Lord Murugan, and she was delighted." },
    ],
    moral: { ta: "எவ்வளவு கற்றாலும் பணிவு வேண்டும்.", en: "However much we learn, we should stay humble." },
  },
];

export type Song = { id: string; title: string; tamil: string; author: string; lines: Verse[] };

export const SONGS: Song[] = [
  {
    id: "aathichoodi",
    title: "Aathichoodi",
    tamil: "ஆத்திசூடி",
    author: "Avvaiyar",
    lines: [
      { ta: "அறம் செய விரும்பு", tr: "Aram seya virumbu", en: "Love doing good" },
      { ta: "ஆறுவது சினம்", tr: "Aaruvadhu sinam", en: "Let anger cool down" },
      { ta: "இயல்வது கரவேல்", tr: "Iyalvadhu karavel", en: "Don't hide what you can give" },
      { ta: "ஈவது விலக்கேல்", tr: "Eevadhu vilakkel", en: "Never stop others from giving" },
      { ta: "உடையது விளம்பேல்", tr: "Udaiyadhu vilambel", en: "Don't boast about what you have" },
      { ta: "ஊக்கமது கைவிடேல்", tr: "Ookkamadhu kaividel", en: "Never give up your enthusiasm" },
    ],
  },
  {
    id: "kondrai-vendhan",
    title: "Kondrai Vendhan",
    tamil: "கொன்றை வேந்தன்",
    author: "Avvaiyar",
    lines: [
      { ta: "அன்னையும் பிதாவும் முன்னறி தெய்வம்", tr: "Annaiyum pidhaavum munnari dheivam", en: "Mother and father are the first gods we know" },
      { ta: "ஆலயம் தொழுவது சாலவும் நன்று", tr: "Aalayam thozhuvadhu saalavum nandru", en: "Praying at the temple is very good" },
      { ta: "இல்லறம் அல்லது நல்லறம் அன்று", tr: "Illaram alladhu nallaram andru", en: "There is no virtue greater than family life" },
      { ta: "ஈயார் தேட்டை தீயார் கொள்வர்", tr: "Eeyaar thettai theeyaar kolvar", en: "Wealth hoarded by those who never share is taken by the wicked" },
    ],
  },
  {
    id: "kural-100",
    title: "Thirukkural 100",
    tamil: "திருக்குறள் 100",
    author: "Thiruvalluvar",
    lines: [
      { ta: "இனிய உளவாக இன்னாத கூறல்", tr: "Iniya ulavaaga innaadha kooral", en: "Speaking harsh words when sweet words are there" },
      { ta: "கனியிருப்பக் காய்கவர்ந் தற்று", tr: "Kaniyiruppak kaaikavarn thatru", en: "is like picking a raw fruit when ripe ones are near" },
    ],
  },
];

export type Letter = { letter: string; tr: string; word: string; wordTr: string; meaning: string; emoji: string };

/** Tamil vowels (உயிர் எழுத்துகள்) with simple example words. */
export const LETTERS: Letter[] = [
  { letter: "அ", tr: "a", word: "அம்மா", wordTr: "ammaa", meaning: "mother", emoji: "👩" },
  { letter: "ஆ", tr: "aa", word: "ஆடு", wordTr: "aadu", meaning: "goat", emoji: "🐐" },
  { letter: "இ", tr: "i", word: "இலை", wordTr: "ilai", meaning: "leaf", emoji: "🍃" },
  { letter: "ஈ", tr: "ii", word: "ஈ", wordTr: "ee", meaning: "housefly", emoji: "🪰" },
  { letter: "உ", tr: "u", word: "உலகம்", wordTr: "ulagam", meaning: "world", emoji: "🌍" },
  { letter: "ஊ", tr: "uu", word: "ஊசி", wordTr: "oosi", meaning: "needle", emoji: "🪡" },
  { letter: "எ", tr: "e", word: "எலி", wordTr: "eli", meaning: "mouse", emoji: "🐭" },
  { letter: "ஏ", tr: "ee", word: "ஏணி", wordTr: "eni", meaning: "ladder", emoji: "🪜" },
  { letter: "ஐ", tr: "ai", word: "ஐந்து", wordTr: "aindhu", meaning: "five", emoji: "🖐️" },
  { letter: "ஒ", tr: "o", word: "ஒட்டகம்", wordTr: "ottagam", meaning: "camel", emoji: "🐫" },
  { letter: "ஓ", tr: "oo", word: "ஓடம்", wordTr: "odam", meaning: "boat", emoji: "⛵" },
  { letter: "ஔ", tr: "au", word: "ஔவையார்", wordTr: "Avvaiyaar", meaning: "the poet Avvaiyar", emoji: "👵" },
];

export type Thinai = {
  id: string;
  name: string;
  tamil: string;
  land: string;
  flower: string;
  life: string;
  colors: [string, string];
};

/** The five landscapes (ஐந்திணை) of Sangam poetry, as described in Tolkappiyam. */
export const THINAI: Thinai[] = [
  { id: "kurinji", name: "Kurinji", tamil: "குறிஞ்சி", land: "Mountains", flower: "Kurinji flower", life: "People gathered honey and grew millet on the hills.", colors: ["#7138DB", "#6ACDFF"] },
  { id: "mullai", name: "Mullai", tamil: "முல்லை", land: "Forests & pastures", flower: "Mullai (jasmine)", life: "Herders looked after cattle in the woods.", colors: ["#62D99B", "#2f9e5b"] },
  { id: "marutham", name: "Marutham", tamil: "மருதம்", land: "Farmlands by rivers", flower: "Marutham tree blossom", life: "Farmers grew rice in green paddy fields.", colors: ["#FFD447", "#7ccf5a"] },
  { id: "neithal", name: "Neithal", tamil: "நெய்தல்", land: "Seashore", flower: "Neithal (water lily)", life: "Fisherfolk sailed boats and made salt.", colors: ["#6ACDFF", "#2346a8"] },
  { id: "paalai", name: "Paalai", tamil: "பாலை", land: "Dry, parched land", flower: "Paalai tree", life: "Travellers crossed hot, dry paths.", colors: ["#FF934A", "#c2410c"] },
];
