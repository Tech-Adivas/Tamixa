package com.tamixa.composeapp.generated.resources

import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.FontResource

/**
 * Primary UI typeface: **Plus Jakarta Sans** (variable wght), bundled under `composeResources/font/`.
 * License: SIL Open Font License 1.1 — [google/fonts ofl/plusjakartasans](https://github.com/google/fonts/tree/main/ofl/plusjakartasans).
 */
@OptIn(ExperimentalResourceApi::class)
val tamixaUiSansFont: FontResource
    get() = Res.font.plus_jakarta_sans_variable

/** Marutham (Twilight) body face: **Nunito** (variable wght), as on the website. SIL OFL 1.1 (google/fonts ofl/nunito). */
@OptIn(ExperimentalResourceApi::class)
val tamixaMaruthamBodyFont: FontResource
    get() = Res.font.nunito_variable

/** Marutham (Twilight) heading face: **Fraunces** (variable), as on the website. SIL OFL 1.1 (google/fonts ofl/fraunces). */
@OptIn(ExperimentalResourceApi::class)
val tamixaMaruthamDisplayFont: FontResource
    get() = Res.font.fraunces_variable

/** Italic Fraunces, used for the gold "Live the Experience" style headline. */
@OptIn(ExperimentalResourceApi::class)
val tamixaMaruthamDisplayItalicFont: FontResource
    get() = Res.font.fraunces_italic_variable
