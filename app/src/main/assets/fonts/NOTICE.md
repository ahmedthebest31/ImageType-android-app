# Fonts bundled in this app

Every font this app offers is a file in this folder. Nothing is downloaded at runtime.

All of them are licensed under the SIL Open Font License, Version 1.1, reproduced in full at the end of this file.

| File | Family | Copyright | Source |
| --- | --- | --- | --- |
| `amiri-regular.ttf` | Amiri | Copyright 2010-2022 The Amiri Project Authors (https://github.com/aliftype/amiri). | bundled before this change; upstream https://github.com/aliftype/amiri |
| `cairo-regular.ttf` | Cairo | Copyright 2009 The Cairo Project Authors (https://github.com/Gue3bara/Cairo) | https://github.com/google/fonts/blob/main/ofl/cairo/Cairo%5Bslnt,wght%5D.ttf (Cairo 3.130, made into a static regular, see below) |
| `cairo-bold.ttf` | Cairo | Copyright 2009 The Cairo Project Authors (https://github.com/Gue3bara/Cairo) | https://github.com/google/fonts/blob/main/ofl/cairo/Cairo%5Bslnt,wght%5D.ttf (Cairo 3.130, instanced at weight 700, see below) |
| `amiri-bold.ttf` | Amiri | Copyright 2010-2022 The Amiri Project Authors (https://github.com/aliftype/amiri). | https://github.com/google/fonts/blob/main/ofl/amiri/Amiri-Bold.ttf |
| `reemkufi-regular.ttf` | Reem Kufi | Copyright 2015-2022 The Reem Kufi Project Authors (https://github.com/aliftype/reem-kufi), with Reserved Font Name "Josefin Sans". | https://github.com/google/fonts/blob/main/ofl/reemkufi/ReemKufi%5Bwght%5D.ttf (instanced at weight 400) |
| `arefruqaa-regular.ttf` | Aref Ruqaa | Copyright 2015-2020 The Aref Ruqaa Project Authors (https://github.com/alif-type/aref-ruqaa), with Reserved Font Name EURM10. | https://github.com/google/fonts/blob/main/ofl/arefruqaa/ArefRuqaa-Regular.ttf |
| `lemonada-regular.ttf` | Lemonada | Copyright 2011 The Lemonada Project Authors (https://github.com/Gue3bara/Lemonada) | https://github.com/google/fonts/blob/main/ofl/lemonada/Lemonada%5Bwght%5D.ttf (instanced at weight 400) |
| `montserrat-regular.ttf` | Montserrat | Copyright 2024 The Montserrat.Git Project Authors (https://github.com/JulietaUla/Montserrat.git) | https://fonts.gstatic.com/s/montserrat/v31/JTUHjIg1_i6t8kCHKm4532VJOt5-QNFgpCtr6Hw5aX8.ttf |
| `notosansarabic-regular.ttf` | Noto Sans Arabic | Copyright 2022 The Noto Project Authors (https://github.com/notofonts/arabic) | https://fonts.gstatic.com/s/notosansarabic/v33/nwpxtLGrOAZMl5nJ_wfgRg3DrWFZWsnVBJ_sS6tlqHHFlhQ5l3sQWIHPqzCfyGyfuXqF.ttf |
| `opensans-regular.ttf` | Open Sans | Copyright 2020 The Open Sans Project Authors (https://github.com/googlefonts/opensans) | https://fonts.gstatic.com/s/opensans/v44/memSYaGs126MiZpBA-UvWbX2vVnXBbObj2OVZyOOSr4dVJWUgsjZ0B4gaVc.ttf |
| `oswald-regular.ttf` | Oswald | Copyright 2016 The Oswald Project Authors (https://github.com/googlefonts/OswaldFont) | https://fonts.gstatic.com/s/oswald/v57/TK3_WkUHHAIjg75cFRf3bXL8LICs1_FvsUZiYA.ttf |

The files added in that change (Montserrat, Noto Sans Arabic, Open Sans, Oswald) are the static 400-weight TrueType files Google Fonts serves for those families, fetched from the URLs above.

Lato and Raleway were removed: they were near-duplicates of Open Sans and Montserrat, and the space went to Arabic faces and to real bold weights, which the app did not have at all. They are the subsets Google serves by default: the five Latin families carry Latin, punctuation and the usual symbols, and Noto Sans Arabic carries Arabic and Latin. Characters outside those ranges are drawn with the device's own fallback font, as before.

Amiri was already in the repository; its copyright line is recorded here for completeness.

Cairo was already offered, but the file behind it was not a font: it was a GitHub "page not found" web page saved under a .ttf name, so Cairo never loaded and the default family drew as the system font.

The Cairo file here comes from the Google Fonts repository, which publishes Cairo only as a variable font. Google's font API serves a Latin-only subset for Cairo when no text is requested, and that subset has no Arabic glyphs, so it is not used here. Instead the variable font was instanced at weight 400 and slant 0 with fonttools 4.65.0 (`fontTools.varLib.instancer`), then subset to Latin, Latin-1, general punctuation, currency, and the Arabic blocks (`fontTools.subset`), keeping all layout features so Arabic still shapes. Result: a static TrueType file, 74,888 bytes, family "Cairo", weight 400. The Cairo licence declares no Reserved Font Name, so the family name is kept.

## The second set of changes

- `cairo-bold.ttf` is the Cairo variable font instanced at weight 700 and slant 0, then subset to the same ranges as the regular file. Cairo declares no Reserved Font Name, so the family name is kept.
- `amiri-bold.ttf` is Amiri's own Bold file, subset to the same ranges as the rest. Amiri declares no Reserved Font Name, so it is kept as Amiri.
- `amiri-regular.ttf` is now the same file subset to those ranges rather than the full font, which is what paid for the bold cut without growing the app.
- `reemkufi-regular.ttf` and `lemonada-regular.ttf` are their variable fonts instanced at weight 400 and subset. Reem Kufi reserves the name "Josefin Sans" and Lemonada reserves none, so neither name needed changing.
- `arefruqaa-regular.ttf` is the static regular, subset. Aref Ruqaa reserves the name EURM10, not its own.
- Subsetting keeps the same Unicode ranges as the rest of the folder and all layout features, so Arabic still shapes and the presentation forms are still there for text pasted from older documents.

Every font in this folder is now checked by FontAssetIntegrityTest, which reads the bytes and requires a real font carrying the family name it is offered under, with the tables a renderer needs and a glyph for the scripts the family claims.

## SIL Open Font License, Version 1.1

SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007
-----------------------------------------------------------

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide
development of collaborative font projects, to support the font creation
efforts of academic and linguistic communities, and to provide a free and
open framework in which fonts may be shared and improved in partnership
with others.

The OFL allows the licensed fonts to be used, studied, modified and
redistributed freely as long as they are not sold by themselves. The
fonts, including any derivative works, can be bundled, embedded, 
redistributed and/or sold with any software provided that any reserved
names are not used by derivative works. The fonts and derivatives,
however, cannot be released under any other type of license. The
requirement for fonts to remain under this license does not apply
to any document created using the fonts or their derivatives.

DEFINITIONS
"Font Software" refers to the set of files released by the Copyright
Holder(s) under this license and clearly marked as such. This may
include source files, build scripts and documentation.

"Reserved Font Name" refers to any names specified as such after the
copyright statement(s).

"Original Version" refers to the collection of Font Software components as
distributed by the Copyright Holder(s).

"Modified Version" refers to any derivative made by adding to, deleting,
or substituting -- in part or in whole -- any of the components of the
Original Version, by changing formats or by porting the Font Software to a
new environment.

"Author" refers to any designer, engineer, programmer, technical
writer or other person who contributed to the Font Software.

PERMISSION & CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining
a copy of the Font Software, to use, study, copy, merge, embed, modify,
redistribute, and sell modified and unmodified copies of the Font
Software, subject to the following conditions:

1) Neither the Font Software nor any of its individual components,
in Original or Modified Versions, may be sold by itself.

2) Original or Modified Versions of the Font Software may be bundled,
redistributed and/or sold with any software, provided that each copy
contains the above copyright notice and this license. These can be
included either as stand-alone text files, human-readable headers or
in the appropriate machine-readable metadata fields within text or
binary files as long as those fields can be easily viewed by the user.

3) No Modified Version of the Font Software may use the Reserved Font
Name(s) unless explicit written permission is granted by the corresponding
Copyright Holder. This restriction only applies to the primary font name as
presented to the users.

4) The name(s) of the Copyright Holder(s) or the Author(s) of the Font
Software shall not be used to promote, endorse or advertise any
Modified Version, except to acknowledge the contribution(s) of the
Copyright Holder(s) and the Author(s) or with their explicit written
permission.

5) The Font Software, modified or unmodified, in part or in whole,
must be distributed entirely under this license, and must not be
distributed under any other license. The requirement for fonts to
remain under this license does not apply to any document created
using the Font Software.

TERMINATION
This license becomes null and void if any of the above conditions are
not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT
OF COPYRIGHT, PATENT, TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE
COPYRIGHT HOLDER BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
INCLUDING ANY GENERAL, SPECIAL, INDIRECT, INCIDENTAL, OR CONSEQUENTIAL
DAMAGES, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
FROM, OUT OF THE USE OR INABILITY TO USE THE FONT SOFTWARE OR FROM
OTHER DEALINGS IN THE FONT SOFTWARE.
