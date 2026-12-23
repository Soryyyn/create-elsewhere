"""The void's blocks, drawn by hand: 16 rows of 16 letters each. A letter is a shade of the block's ramp in
`void_textures.py`, from `a`, the darkest; a dot is clear."""

DRIFTSTONE = '''
eeeffeeedddeeeee
feeeeeddeedcceee
eeddddeeeedddgee
edccbddeeeefggee
edcbccdgeeeeeeed
fdcccdfgeeeffeee
eeefdfgeeddeeddd
ddeeggfeddcddeee
dfeeeeeeddccdfee
eeeeeeffeddddgee
eeeeeeeeeefggeee
eeddeeefffeeeeee
edccdfeeeeeeeedd
edcddgeeddeedccd
eefggeeedcdfeefg
eeeeeeeeefgeeeee
'''

DARK_DRIFTSTONE = '''
cccceeeeeccccccc
cceddddddddecccc
ccdddddddddddccc
cccbbaaaabbbcccc
ccccccccccccceee
eeeccccccccceddd
dddecccccccccbbb
bbbbcccceeeccccc
ccccccedddddeccc
ccccccccbbbbbccc
cccaabcccccccccd
eecccccccccceeed
ddeecccccccedddd
ddddccceecccbbbc
bbbcccddddcccccc
cccccccbbccccccc
'''

TIDESTONE = '''
cddcbaccdcbabdcb
cddcbaccdcbabdcb
cedcbaccdcbacdcb
ceddcacdcbbacecb
cdedcbcdcbaacecb
cdeedcbccbabcdcb
bcdedcbacbabcdcc
bccdccbaccacddcc
bbccccbacdacedcc
bbccbbabceacedcb
bccdcbabcdacdcbb
ccddcbaccdabdcbb
cdedcbacdcbabcbc
cdfdcbacdcbabccc
cdedcbacdcbabdcb
cdedcbaccdbabdcb
'''

# the same edges as TIDESTONE, so the strands run on from one into the other
TIDESTONE_OTHER = '''
cddcbaccdcbabdcb
cddcbaccdcbabdcb
cedcbaccdcbacdcb
cedcbbaccdcbcdcb
cdedcbaccedcbdcb
ccdedcbabcfdcbcb
cccdedcaacedcacb
bccdedcbabddcacb
bbccdcbaaccdbacb
bbccbbaccbacdcbb
bccbbaceecbacdcb
ccbabacfdcbacdcb
cdbbacedcbaabdcb
cdcbacdcdcbabccb
cdedcbacdcbabdcb
cdedcbaccdbabdcb
'''

TIDESTONE_TOP = '''
cccbbdddccbbbccc
cddccbcccbdeedcb
deedcbbbcdeddcbb
dddcbabbcddccbbb
cccbaaccbccbbbcc
bbaaacddccbaacdd
bcccbceedcbaadde
cddecbddccbacccd
cdccbbccbbbbbbbc
bbbbaabbbbdddcbb
abdddcaacdeeddca
bdeeedcabddddccb
cdedddcabccccbbb
cddccbbaabbbbaac
bccbbbbbccbaacdd
cccbbbccccbbbccc
'''

UNDERMOSS = '''
bcddcbabccbaabcc
cdeedcacddcbacde
defedcbcdedcbcee
deeddbabddcbacde
cdddcbaabcbabbcd
bccbbabcbaabcbbc
abbaabcddbacddca
aaabbcdedcaceedb
cbabcdefedbdefdc
dcbacdeedcbcdedb
edcabdddcbabcdca
ddbaabccbaaabbbb
ccbbcbaaabcbaaab
babcdcbabddcbabc
aacdedcacdedbabd
abcdedbabcdcaabc
'''

MOSS_FRINGE = '''
................
................
................
................
................
................
................
................
................
..d.........d...
.ded.....d..de..
deed..d.deddeed.
ddecddeddeeddedd
cddcdeedcdedcddc
bccbcddcbcdcbccb
abbabccbabcbabba
'''

MOSS_STRANDS = '''
.d.c..d..c.d..c.
.d.c..d..c.d..c.
.d.d..c..d.c..d.
.c.d..c..d.cd.d.
.c.e..d..e.d..d.
.dd...dc...d..e.
.d....d....e....
.e....e....e....
.f....e....f....
......f.........
......g.........
................
................
................
................
................
'''

PLUMBWOOD_LOG = '''
cdedcacddcadeedb
cdedbadeedadeedb
bdedbcdeedbcdeca
bcdcaddeedcbddca
acdbadeefdcacdbc
abcacdeeedcabcad
dabacddeecbcaace
ecabbddedcadcade
edbcacdddbaddbde
edcdabddcacedcde
eecdbaccbadeecde
edbecabbacdeedcd
ddbedaaabcdeedbd
dcaedcbcbcdedcbc
cbadedadcbdddbac
bacdedaddbcdcacb
'''

PLUMBWOOD_LOG_TOP = '''
bcdcbcddcbcddcbb
cdeefeeffeefeedc
defgggfggggfgfec
cegfeeefeeefgged
bfgefgggggfefgfd
cegegfeeefgfegec
defegefggfegefeb
dfgfgegcdgegegfc
cfgegegdcgegfgfd
begegfeggfegeged
cefefgfeeefgefec
dfgfegggfggeegfb
deggeeefeeefggec
cefggfggggfggfed
bdeefeefeefeeedc
bbcdcbcddcbcdcbb
'''

UMBRITE_LAMP = '''
deeeeeeeeeeeeedb
efdddddddddddfda
edcbaaaaaaaabcca
edbatuuuuuutabca
edatuvwwwwvutaca
edauvwxxxxwvuaca
edauwxyyyxwvuaca
edauwxyyyyxwuaca
edauwxyyyyxwuaca
edauvwxyyxxwuaca
edauvwxxxxwvuaca
edatuvwwwwvutaca
edbatuuuuuutabca
efcbaaaaaaaabeca
ddccccccccccccca
baaaaaaaaaaaaaaa
'''

DARK_DRIFTSTONE_TOP = '''
cccccdddcccccccc
ccddcccccccdeecc
cdbbbbccccdddddc
dbbbbbecccbbbccc
dbbbbbeccbbbbbec
dcbbbeeccbbbbecc
ccdeeecccceeeccc
ccccccddcccccccc
dcccccdbbbdcccdd
cccccdbbbbecccce
eeccccbbbeecccbb
dddecccceecccbbb
cccccccccccccdee
ccbbcccdddcccccc
cbbbecccccccbbcc
cceeccccccccccec
'''

DRIFTSTONE_BRICKS = '''
ggffggggggfbcfgg
eeeeeeeeeeebfeee
eeeeeeeeeedbfeee
eeedeeeeeeebfeed
eeddfeeeeeebfeee
eeefeeeeeeebfdee
eeeeeeeeeeebfeee
eeeeeeedeeabfeee
ddddddddccdccddd
bbbbbbbbbbbbbbbb
fffbcgggggggfffg
eeebfeeeeeeeeeee
eeebfeeeedfeeeee
deebfeeeeeeeccde
ddccddddddcbfddd
bbbbbbbbbbbbbbbb
'''

DARK_DRIFTSTONE_BRICKS = '''
eeeeeeeeeeeeecac
dddccdddddddddda
dddccddddddddcca
cccccccccbbcccba
aaaaaaaaaaaaaaaa
ddddddaeeeeeeeee
ccccccacdddddddc
aaaaaaaaaaaaaaaa
eeeeeeecaceeeeee
ddddddddaedddddd
ddddccddaeddddcc
cccccccbadcccccc
aaaaaaaaaaaaaaaa
eeeeeeeeeeeaeddd
dddddddddccacccc
aaaaaaaaaaaaaaaa
'''

TIDESTONE_BRICKS = '''
eeeeeddaeeeeecba
eddddccaedcccaba
edccccbaedccbaaa
edccccbaaaaaaeea
edccdcbaedeeedca
edcddcbaedccccba
edcddcbaedccccba
ddcddcbaedcdccba
dccdcbbaaedcdcba
dcccdbbbaedccdca
dcccccbbaedccccb
aaacccceaedcdcca
edeaaaaadedccdcb
edccedccaedccccb
dccccbbbaddccccb
dccbbbbbaacbbbaa
'''

PLUMBWOOD_PLANKS = '''
ffgfffffeffgffcf
feeeffeeeefffecf
eeffeeefffeeeece
cddddcddddddcdcd
fgffefcffffgffff
eefffecfeeffeeef
efeeefceffeeeffe
ddddcdcdddcddddd
fffeffffffcffgff
feddefffeecfeeff
eedceeeeefceffee
dddddcddddcdddcd
ffcffgfffeffffff
efcfeeefddeffeee
eeceffeedceeeffe
ddcddddcddddcddd
'''

PLUMBWOOD_LEAVES = '''
bbeeb..bcbab.bba
.egfdb.bb.abeeb.
aefecba.bb.egfdb
bdfdc.beeb.efecb
bbecb.egfdbdfdc.
.adb.befecbbecba
abb.badfdc.adb.b
beb.bbbecba.bb.b
egdbeebdb.b.beeb
efcegfd.babbegfd
decefecb.eebefec
bcbdfdcbegfddfdc
.babecb.efecbecb
b.badb.bdfdcadb.
bb.bb.babecb.bbb
abbb.bb.bdb.bbab
'''

DRIFTSILVER = '''
................
...........vv...
..wvu.....wvut..
.vvuutt....tts..
..tuutts....s...
....tts.........
.....s......vu..
......vu...wvuts
.....wvuut..tts.
....vuutts......
......ttss......
.......s......uv
.vv..........wvu
wvuut.........ts
.tts..........s.
................
'''

LITTORITE_BLOCK = '''
cdbcedcbdecbcdfd
cebcedcbdfdbcdfd
becdfdbcdfdbddec
becdfdbcefdcdeec
cecdfcaceedcdedb
cfdcecadeecbdfdb
dfdcebbdfecbdfda
dfdbdbcdfdbacfdb
dgdbdbcefdbbcecb
dfcaccdegdacdecc
efcacddffcacedbd
eecbcdefecbdedad
debbdeefdbcdfcad
ddbcdfdedbcefcbc
cdbcdfddcadefdbc
cdaceecccbdeedcd
'''

LITTORITE_CLUSTER = '''
.......g........
.......f....g...
...g...fd...f...
...f...fd..fd...
...fd..fc..fd...
....fd.ec..ec...
g...ed.ec.fc..g.
fd..ec.ec.ec.fd.
.fd..ecdb.eb.ec.
.ec..ecdbdb.ec..
..ec.dcdbdb.db..
..dc.dcdacadb...
...db.dcacadb...
...dbdcbacbda...
....cbcbabcba...
....bababaab....
'''

LITTORITE_SHARD = '''
.............bb.
............bfb.
...........bfea.
...........bea..
..........bfda..
.........bfeca..
..bb.....bfda...
..bfb...bgeca...
...bfb..beda....
...bedabfeca....
....bedbfda.....
....bdcbeca.....
.....bccdca.....
.....abccba.....
......aaaa......
................
'''

PELAGITE_BLOCK = '''
ddddefcccccbddee
dddefcccccbdddee
ddefcccccbedddde
defcccccbeeedddd
efbccccbefeeeddd
fbbbccbefffeeedd
cbbbbbdeefffeeef
cccbbgddeefffefb
ccccgfdddeeeefbc
cccgeefdddeefbbc
ccgeeeefdddfbbbc
cgeeeddefdfcbbbb
geeeddddegccbbbc
beeddddfgccccbbd
bbdddddgcccccbdd
cdddddfcccccbdde
'''

PELAGITE_CLUSTER = '''
................
........gg......
.......gffe.....
......gffeed....
......ffeedc....
..gg..feedcc....
.gffe.feedcb.gg.
.ffeedeedccbgfe.
.feedceedcbbfed.
..edccedccbfedc.
..edcbedcbbeedb.
...dcbddcbaedcb.
...dcbdccbadcb..
....cbdcbbadcb..
....cbccbaacb...
.....abbaaab....
'''

PELAGITE_SHARD = '''
..........bb....
.........bfeb...
........bfgeca..
.......bffedca..
......bfffedca..
......beeefdca..
.....bdeefdcca..
.....bdeeedca...
....bdeefdcca...
....bdeeedca....
...bdeefdcca....
...bdeeedca.....
...acdeecca.....
....acdcca......
.....aaaa.......
................
'''

UMBRITE_BLOCK = '''
gfffffcggffffffc
feeeedbgfeeeeedb
fegfddbfecbbbbeb
fefdbdbfebaaaceb
fedbbdbfebabcdeb
fddddcbfebacedeb
cbbbbbafebcdddeb
feeeeecfdeeeeedb
eddddcbcbbbbbbba
edfeccbfeeecgffc
edccccbeddcbfedb
cbbbbbaeddcbfgdb
gffffeceddcbfddb
feeeedbedccbedcb
eeedddbdcccbeccb
cbbbbbabbbbabbba
'''

UMBRITE_CLUSTER = '''
................
................
................
......ggggf.....
......gffed.....
......feedc.....
..gggfeedcc.....
..gffdddccbgggf.
..feecgggggffed.
..fedcgfffefedc.
..ddccgfeedeedb.
.ggggfgfeddcccb.
.gffecfeddcgggf.
.feedcfddccgfec.
.fedcbddccbfedb.
..cbbaccbbaecba.
'''

UMBRITE_SHARD = '''
................
................
.....bbbbbbbb...
....beffffeca...
...beffgfecca...
..beeeeeedcca...
..bdddddedcca...
..bdedddedcba...
..beddddedbbbb..
..bddddcedbffea.
..bddcccdbfeeca.
..acccccabdddca.
...aaaaaabdcca..
.........aaaa...
................
................
'''

HADALITE_BLOCK = '''
bbcbabdbbabcbbab
bcecbbebbbcebabb
abdbcbfbcbbdbbcb
bbddbcfcbdbdcdba
cbecbbgbbcdedbbb
ecebadfdbbbfbbac
bdfbbbfbcbcfcbbe
bbfdbbedbdbfbdbd
bcfbdbebbbdfdbcb
dbebbbdbabbebbbb
bbdbbcecbbcecbac
acecbbdbbdbdbdbb
bbdbabcbbbbcbbba
bbcbbdbabcbbabdb
cbbacfcbcecbbcfc
babcbebcbdbbcbeb
'''

HADALITE_CLUSTER = '''
.......g........
.......f........
....g..fe..g....
.....f.fe.f.....
.g....efde....g.
..f...dfd....f..
...fe..fd..ef...
....ed.ed.ed....
g....dcedcd....g
.f....dedd....f.
..fe...ed...ef..
...eed.dc.dee...
.....dcdcdc.....
..gf..cccc..fg..
....edcbbcde....
.....bbaabb.....
'''

HADALITE_SHARD = '''
.............bb.
............bfa.
.....bb....bfea.
.....bfb..bfea..
..b..bfeb.bgda..
..bb..bedbfebbb.
..bfb.bcdbgdbfa.
...beb.bcfebfda.
...bddbbdgdeea..
....bcddcfeda...
.....bccdgca....
......acefa.....
.....bcdca......
....bccba.......
....aaaa........
................
'''
