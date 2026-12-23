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
cddccbcccbbccddc
deedcbcdddcbcddd
deddcbdeedccbccc
cddccbdeddccbbbb
bccbbbcdddcbcdcb
bbbcccbcccbcdedc
ccbdeecbbbbcddcc
cbcdedccbcddccbb
bbcdddcbcdeedcbc
bbbcccbbcdeddcbc
cdcbbbbbccddccbb
deecbcddcbcccbcd
dedcbdeddcbbbcde
ccccbcddccbccbcc
bbbbbbcccbcdddcb
bccbcbbbbbcdedcb
'''

MOSS_FRINGE = '''
................
................
................
................
................
................
................
.........ff.....
........feed....
..ff....feec....
.feed...eddc..f.
.eedc..fedccc.fe
feddcbfeedcbbfee
eddccbeddcbbbedd
cccbbbdccbbacdcc
bbbbaacbbaaabbba
'''

MOSS_STRANDS = '''
.dcc...edc...dc.
.edc...edcc..dc.
.edc..ed.dc.edc.
edcec.ed.dc.ed..
ed.ec.ec..ecedc.
ed..ececd.ec.dc.
fe..ec.ed.ed.ec.
gf..ed.ec..ec.f.
....ed.ec..ec.g.
...ed..fe...ec..
...ec..gf...ed..
...ec.......ed..
..fed......fec..
.hgf.......hgf..
.gf........gfe..
................
'''

MOSS_GLOW = '''
................
................
...ff...........
..fggf..........
..fghf..........
...ff...........
................
................
................
..........ff....
.........fhgf...
.........fggf...
..........ff....
................
.....fg.........
.....ff.........
'''

PLUMBVINE_PLANT = '''
.......cd.......
..ffe..cd.......
.feeddccd.......
.edddcc.cd......
edcc....cdffe...
dc......cdfeed..
c......cd.ceddc.
......cd....cdc.
...ffecd.....cb.
..feeddcd.......
.edddc..cd......
.edc....cdff....
.dc....cdcfeee..
.c.....cd.ceddd.
.......cd...cdc.
.......cd....c..
'''

PLUMBVINE = '''
.......cd.......
..ffe..cd.......
.feeddccd.......
.edddcc.cd......
edcc....cdffe...
dc......cdfeed..
c......cd.ceddc.
......cd....cdc.
...ffecd.....cb.
..feeddcd.......
.edddc..cd......
.edc...fcde.....
.dc...feecdfe...
.c....edccdeed..
.......cfgfdc...
........ghg.....
'''

PLUMBVINE_PLANT_BERRIES = '''
................
................
..........c.....
.........bbb....
........cefdb...
........defdb...
........ddddb...
....c...cddcb...
...bbb...bbb....
..cefdb.........
..defdb.........
..ddddb.........
..cddcb.........
...bbb..........
................
................
'''

PLUMBVINE_BERRIES = '''
................
................
................
................
................
................
....c...........
...bbb.....c....
..cefdb...bbb...
..defdb..cefdb..
..ddddb..defdb..
..cddcb..ddddb..
...bbb...cddcb..
..........bbb...
................
................
'''

PLUMBGLOBE = '''
bbbbbbbbbbbbbbbb
bbbbbbbbbbbbbbbb
bbbbbbbbbbbbbbbb
bbbbbbbbbbbbbbbb
bbbbbccccccbbbbb
bbbbbccddccbbbbb
bbbbcdccddbccbbb
bbbccdcdddbccbbb
bbcdbdddedcbccbb
bbcdbdeeedcbccbb
bcdebdeeeddbdccb
bcdebefffedbdccb
bcddbeefeedbdccb
bbcdbdeeeddbccbb
bbccbcddddcbcbbb
bbbbbbccccbbbbbb
'''

PLUMBGLOBE_BOTTOM = '''
bbbbbbbbbbbbbbbb
bbbbbbbbbbbbbbbb
bbcccccddcccccbb
bccddccddccddccb
bccddccddccddccb
bcccddcddcddcccb
bccccdeffedccccb
bcddddfaafddddcb
bcddddfaafddddcb
bccccdeffedccccb
bcccddcddcddcccb
bccddccddccddccb
bccddccddccddccb
bbcccccddcccccbb
bbbbbbbbbbbbbbbb
bbbbbbbbbbbbbbbb
'''

PLUMBGLOBE_CALYX = '''
dddddddddd......
eeddeedddc......
fedcfedccc......
.ec..fec.c......
.dc..ed.........
..c...c.........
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
................
.ff..........ee.
.fedd..ff..ddec.
..eedd.fe.ddec..
..deeeefeeeedd..
....deffffed....
..ffefgggffeee..
.feeeffggffeddd.
..dddeffffeddc..
....deffffed....
..eeeddfeddeec..
..eed..fe..dec..
.eec...ed...cdc.
.cc....dc....cc.
................
................
'''

PLUMBWOOD_LEAVES_GLOW = '''
..hg............
.hgg............
................
.......hg.......
......hgg.......
................
................
................
................
...........hg...
..........hgg...
................
................
................
................
................
'''

PLUMBWOOD_LOG = '''
eddcbeedcbbeddcb
eddcbeddccbeddcb
eddcbeddcbbedccb
edcbbeddcbeddccb
edcbeeddcbeddcbb
ddcbedddcbeddcbe
cbbbedddcbedcbbe
eedcbeddcbbbcbee
eddcbedccbeedbed
eddcbbccbbeddcbd
edccbbbbedddccbd
edcbbeebedddcbbe
edcbeedcbeddcbee
dccbeddcbedccbed
ddcbeddcbbccbedd
eddcbeddcbbbeddc
'''

PLUMBWOOD_LOG_TOP = '''
aabbaabbbaabbbaa
abccccccbccccbba
acggggggggggggca
bcfffffffffggfcb
bcffeeeeeffffgcb
acfeffffeeeffecb
acefffffffffefeb
bcefeeefffffefcb
bcfeefffefffefca
acfefdddeffefecb
acfefffeefffefeb
bcffeeeffffeegca
bbggffffeeefggcb
acfgffffffffgfcb
abeeeeeeeeeeecba
aabbbaaabbbaabaa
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
ffffffffffebffff
eeeddddeeedbeeee
eeeeeeeeddcbedde
bbbbbbbbbbbabbbb
fffbfffffffffeef
eedbeeeedddddeee
ddcbeedddeeeeeee
bbbabbbbbbbbbbbb
ffffffffffffffbf
eddddeeeeeeeedbe
eeeeedddeeedddbd
bbbbbbbbbbbbbbab
fffffffbffffffff
eeeeeedbeeddddee
dddeeecbeeeeeddd
bbbbbbbabbbbbbbb
'''

PLUMBWOOD_LEAVES = '''
bbffebbcbbffdbab
affeedbbafffedab
ccedccaaaeeedcaa
bbddcbfeabeddbbc
aabccfffebbdcbff
ffbbbfeefdbacbff
ffeabeeddcbbbeed
fedcaaddccaffbed
beddbbacccfffebc
abdcbffbbafefdbb
babcafffebeedcaa
ffbbbfeedbbddcbf
ffebaaddccabccbf
feecbbadcbbabbae
beddabbcbffbaabb
bbccbaabfgffbbab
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
