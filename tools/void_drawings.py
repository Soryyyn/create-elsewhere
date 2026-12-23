"""The void's blocks, drawn by hand: 16 rows of 16 letters each. A letter is a shade of the block's ramp in
`void_textures.py`, from `a`, the darkest; a dot is clear."""

DRIFTSTONE = '''
eefffeeeeddeeffe
efddddeefbbdeffe
edbbbbdefcbdeefe
dbbbccbeeggeeeed
ecbccdcgeeeeddee
egccdcgfeeddddde
ffggggfeedbbbbdd
fffffeeedbbbccbe
eeddeeeedbbccdcg
edbbdefeecccdcgf
decbeeffegggggff
eeggeeedddeffffe
bdeeeedbbbdeefed
cbdefecbbcceeedb
ccgeffegccgfeecc
ggfeffeeggfedegg
'''

DARK_DRIFTSTONE = '''
dddccccdddddcccc
ccccaaaaabcdddcc
cddbaaaabeedcccc
ddeeeeeeeddcccbc
ccdddcccccccbaaa
bccccccdddcbaaab
eecbbbccddddeeef
ddcaaaabccdddddd
dcceeeeedccccccd
ccccddddccbbbbcc
cbcccddccbaaaaab
aaabcccccdfeeeed
aabedcccdddddccc
eeedddcbbccddccc
ddddccbaaaabccdd
ddccccceeeedcccd
'''

TIDESTONE = '''
ccddcbaccdedccbc
ccddcbabcdedcbab
bcddcbaacdedcbab
acdecbaacdddcaab
abdecbaacddcbaac
abdedcabcddcbaac
aacedcacdedcbabc
aacedcacdedccabd
aacddcbddecbcacd
abcddccdedcacbcd
abcdccddedbaccde
acddcbddecbabcde
bcdecacdecaabcdd
cddecabddcaabcdd
cdedcabcdcbacccc
cdedcbaccdcbccbc
'''

TIDESTONE_TOP = '''
cddcbabcddcbbccb
dedcaacdeddcabbb
ddcbabdeedcbacdc
ccbabccddcbabded
bbaacddcbbaacddc
abcbcdedcaabbccb
bddcbcdcbacdcbaa
cdedcbbaacdedcba
bddcbaabbcdddcab
abcbabcdcbcccbab
baaacddedcabaacc
dcbbcdeddcaabcdd
edcabcddcbabdded
ddcaabccbaacdedc
ccbabbbaabbcddcb
bccbbaaabccbccba
'''

UNDERMOSS = '''
bbeedeccbbbbbbbb
beeffeddccbbdedc
eedddeddcbeffedc
feeddddccbeededc
ddddedcccbdddccb
cdccdccbbbbcccbb
bccbccbbeedebbbb
bbbbbbbeffeddcbe
cbddcbeeddeddbfe
cbedcbfdeddccbdd
bbcbbbdddcdccbcc
bdedbbccdcccbbbb
effeddcbbccbdedc
eddeddcbbbeffedc
cddccccbbbddcdcb
bcccbbbbbbbcccbb
'''

MOSS_FRINGE = '''
................
................
................
................
................
................
........ee......
.......effd.....
.......eddc.....
.ee....edcd..ee.
effd...ddcd.eddd
eedd..edccdd.dec
eddcde.dccddedcd
ddccddedcbccddcc
cbbbccccbbbbcbbb
bbabbccbbabbbbab
'''

MOSS_STRANDS = '''
cbccccbcccbcccbc
.dcb.dcb.cc.dcb.
.dc..dc..dc..dc.
.edc.dc..dc..dc.
..dc.edc.ec.edc.
..dc..dc.dc.dc..
..edc.dc.dc.dc..
...dc.ec..edc.c.
..edc.dc...dc.d.
..dc..dc...ec.e.
..ec.edc..edc.g.
..fg.dc...fg....
.....ec...gh....
.....fg.........
.....gh.........
................
'''

MOSS_GLOW = '''
................
................
...g............
..ghg...........
...g............
................
................
................
................
..........hg....
..........g.....
................
................
.............h..
................
................
'''

PLUMBVINE_PLANT = '''
....eefdc.......
..efeddcc.ee....
.eeedcdcdeedd...
.eddcc..cbdedc..
.dcc....cb..cb..
.c......dee.....
.......defeed...
.....eedcdeeedc.
....efdc..ddecc.
...eddcb....dcb.
...dceec.....c..
...effed........
..eeedddcee.....
..eddccceedd....
..dcc..cbdedc...
..c...eec..cb...
'''

PLUMBVINE = '''
....eefdc.......
..efeddcc.ee....
.eeedcdcdeedd...
.eddcc..cbdedc..
.dcc....cb..cb..
.c......dee.....
.......defeed...
.....eedcdeeedc.
....efdc..ddecc.
...eddcb....dcb.
..eeedddc.......
..eddcccdc......
..dcc...dc.ee...
..c....ed.eedd..
......fgf..dc...
......ggg.......
'''

PLUMBVINE_PLANT_BERRIES = '''
................
................
................
...b............
..effd..........
..eedc..........
...dc...........
................
............b...
...........effd.
...........eedc.
............dc..
......b.........
.....effd.......
.....eedc.......
......dc........
'''

PLUMBVINE_BERRIES = '''
................
................
................
...b............
..effd..........
..eedc..........
...dc...........
............b...
...........effd.
....b......eedc.
...effd.....dc..
...eedc.........
....dc..........
................
................
................
'''

# the lit side of the skin above its shaded one, for the faces the game does not shade
PLUMBGLOBE = '''
bccbccccbccb....
cdecdeedcedb....
decdeeeeecdc....
deceeffeecdc....
deceeffeecdc....
decdeeeeecdc....
cddcdeedcddb....
bccbccccbccb....
abbabbbbabba....
bcdbcddcbdca....
cdbcddddcbcb....
cdbddeeddbcb....
cdbddeeddbcb....
cdbcddddcbcb....
bccbcddcbcca....
abbabbbbabba....
'''

PLUMBGLOBE_BOTTOM = '''
bbbbccccccccbbbb
bbcccdbddbdcccbb
bccdcdbddbdcdccb
bcdbdddeeddddbdb
ccddbdeeeedbddcc
cdbddbeffebddbdc
cbbdeefffffeedbc
cddeeffbbffeeddc
cddeeffbbffeeddc
cbbdeefffffeedbc
cdbddbeffebddbdc
ccddbdeeeedbddcc
bcdbdddeeddddbcb
bccdcdbddbdcdccb
bbcccdbddbdcccbb
bbbbccccccccbbbb
'''

PLUMBGLOBE_CALYX = '''
ffee.fe.eedee...
eddc.edccd.dc...
.dc...dd...c....
.c.....c........
................
................
................
................
................
................
................
................
................
................
................
................
'''

PLUMBGLOBE_CROWN = '''
cc............cc
cedd........ddec
.deedc....cdeed.
.dceeec..ceeecd.
..cdeffccffedc..
...cdeffffedc...
....cdfggfdc....
..ccefg..gfecc..
.cdefff..fffedc.
cdeeedfggfdeeedc
...ccdffffdcc...
....cefddfec....
...cefdccdfec...
..cefc....cfec..
..edc......cde..
.cc..........cc.
'''

PLUMBWOOD_LEAVES_GLOW = '''
................
................
..........hh....
..........g.....
................
................
.g..............
................
................
................
................
................
...g............
..hg............
................
................
'''

PLUMBWOOD_LOG = '''
ddcbeddccbeddcbe
ddcbfddccbeddcbe
ddcbedddcbedccbe
dccbedddcbedcbee
dcbeeddccbedcbed
dcbeedccbbeddbed
dcbeddccbeeddbed
ddbeddcbbeddccbe
ddcbddcbfdddccbe
edcbbdcbeddcbcbe
edccbbcbeddcbbde
eddcbedbeddcbedd
eddcbeddbbdcbedd
eddcbeddcbbbeddc
dccbeddccbeedccb
ddcbeddccbfddcbb
'''

PLUMBWOOD_LOG_TOP = '''
abbabbbbabbbbabb
bbccbccccccbccba
bcefffffffffeecb
bcfeeeeeeeeeefcb
cbfeeddddddeefcb
bcfedeeeeeedefcb
bcfdeeffffeedecb
bcfdefddddfededb
bcfdefdcedfededb
bcfdefddffeededb
bcfdeefffeeedecb
acfeddeeeedddecb
bcfeeeddddddceeb
bbeefffffffecdcb
bbccccccbccccbbb
abbbbabbbabbbbba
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
ccdddcccccddcccc
cddccccbbbcdddcc
ddcbbbccaabedddc
dcbaabbccceedccc
dcbaaabeddddccbb
ddcbbbeedccccbaa
cddeeeeddccccbaa
bcdddddcccbbccbb
beccddcccbaabcce
eedcccccbaaabeee
ddddcbbcccbbbeed
ccddbaabcdeeeedd
cccdbaabedddddcc
bbcccbbeedccdccb
abecdeeeddccccba
beedddddccccccbb
'''

DRIFTSTONE_BRICKS = '''
ggffgfdbgffggfdb
geeeeedbgeeeeedb
feeddedbfedeeecb
fedbcedbfeeeeedb
geeggedbgeeecddb
feeeeecbfeeegedb
dddcddcbddcdddcb
bbbbbbbbbbbbbbbb
ffdbggfffgdbgfgg
eedbgeeeeedbgeee
eedbfeeeeedbfede
cedbfeedeecbfdbc
gecbgeeeeedbgegg
eedbfedeeedbfeee
ddcbddddcdcbdddd
bbbbbbbbbbbbbbbb
'''

DARK_DRIFTSTONE_BRICKS = '''
feeefeeeeefeeeca
edddddcdddddddca
dcccdccccdccccba
aaaaaaaaaaaaaaaa
eeeeecafeeefeeee
dddbdcaeddddddcd
cccccbadccdccccc
aaaaaaaaaaaaaaaa
efeeeeeefeecafee
dddddcbddddcaedd
ccdccccccccbadcc
aaaaaaaaaaaaaaaa
eecafeeeefeeeeef
ddcaedddddddcddd
ccbadccdccccccdc
aaaaaaaaaaaaaaaa
'''

TIDESTONE_BRICKS = '''
dcdcacbbbaeeedea
dcccaaaaaaedddca
ccbcaeeddadcccca
dccbaedccadccdca
bcbbaddccadcccba
aaaaadcccadcbcba
eddeadcbcacbbbba
ddccadccbaaaaaaa
dcccacbbbaedeeea
dcdcaaaaaaddccda
dccbaeeedadcccca
dccbadcccadbccca
cbbbadccdadcccba
aaaaadcccacccdba
eedeadccbacbbbba
edccacdcbaaaaaaa
'''

PLUMBWOOD_PLANKS = '''
fffffffffffeedff
eeedddeeeeeeedee
eeeeeeedddddecdd
cccccccccccccbcc
fefdffffffffffff
eeecdddeeeeeeddd
ddecdddddeeeeeee
cccbcccccccccccc
ffffffffffedffff
ddeeeeeeeeedeeee
eeeeddddddecddde
cccccccccccbcccc
fdffffffffffffff
ecddeeeeedddddee
ecddddeeeeeeedde
cbcccccccccccccc
'''

PLUMBWOOD_LEAVES = '''
cbedbbbcacaccbbd
beddcbbccbacbbac
edddcbccbbffbaac
cddcbaacbfeedccc
bbcbcbaabeeeeccc
bbccbeeaaaedcbac
baaceeddcacdbaaa
aaaaedddccccbeea
caaaaddcbccbeedd
cccaaacbaacbeddd
bccbaaaaaeebaddc
ccbbbacceeddcccb
bcffacccedddccbb
afgeedccbbddcbee
deeeddccbbacbcee
dcedcbbbaacccedd
'''

DRIFTSILVER = '''
................
..ssss..........
.stuvts.........
.suwvts.........
..stts..........
................
..........ssss..
.........stuvts.
.........suwvts.
.........sttts..
................
.......sss......
t.....suvts...su
us....stuts...tv
s......sss....ss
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
