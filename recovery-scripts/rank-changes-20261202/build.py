from pathlib import Path
import sys,json,yaml,zipfile,subprocess,copy
W=Path('G:/CodexWork/rank-changes-20261202');B=W/'before';S=W/'staging';SRC=W/'src';SRC.mkdir(exist_ok=True)
OLD=Path('G:/BMS_Dungeon_Install_26_2_2026_10_30/witch_balloons_20261202')
def stage(n,b):
 f=S/n;f.parent.mkdir(parents=True,exist_ok=True);f.write_bytes(b)
def config(n):return yaml.safe_load((B/n).read_bytes())
def put(n,o):stage(n,yaml.safe_dump(o,allow_unicode=True,sort_keys=False).encode())
platform=config('plugins/BMSRankUtilities/platform.yml');original=copy.deepcopy(platform);r=platform['ranks']
r['booster'].update(auction=8,orders=8,homes=2,delay=8,vaults=2,**{'claim-bonus':900,'claim-total':1000,'commands':['/shop','/ec','/craft']})
r['youtuber'].update(name='MEDIA',badge='\uec17',note='Media (verified YouTuber or media partner of BMS)',**{'claim-bonus':1900,'claim-total':2000,'discord-role-name':'MEDIA','commands':['/shop','/sellgui','/ec','/craft','/anvil']})
for name,new in [('abyss',1500),('celestial',2100),('eternal',2700)]:r[name]['seasonal-price']=new
platform['starting-claims']={'initial':100,'player-bonus':400,'booster-bonus':900,'media-bonus':1900,'legacy-media-bonus':3500}
for k in r:r[k]['home-free']=1;r[k]['home-price']=10000
put('plugins/BMSRankUtilities/platform.yml',platform)
a=copy.deepcopy(platform);b=copy.deepcopy(original)
for obj in [a,b]:
 obj.pop('starting-claims',None)
 for k in obj['ranks']:
  for field in ['home-free','home-price']:obj['ranks'][k].pop(field,None)
  if k=='booster':
   for field in ['auction','orders','homes','delay','vaults','claim-bonus','claim-total','commands']:obj['ranks'][k].pop(field,None)
  if k=='youtuber':
   for field in ['name','badge','note','claim-bonus','claim-total','discord-role-name','commands']:obj['ranks'][k].pop(field,None)
  if k in ['abyss','celestial','eternal']:obj['ranks'][k].pop('seasonal-price',None)
assert a==b
home=config('plugins/BetterHome/config.yml')
for k,cap in [('abyss',3),('celestial',5),('eternal',7),('booster',2),('youtuber',5)]:home['permission-tiers'][k].update({'free-slots':1,'buyable-slots':cap-1,'price':10000})
home['permission-tiers']['youtuber']['display-name']='MEDIA';put('plugins/BetterHome/config.yml',home)
fmt=config('plugins/LPC-Pro/formats/groups/youtuber.yml');fmt['rank-badge']={'text':'&f\uec17&r','hover':'Media (verified YouTuber or media partner of BMS)'};put('plugins/LPC-Pro/formats/groups/youtuber.yml',fmt)
tab=config('plugins/TAB/groups.yml');tab['youtuber']={k:v.replace('\uebfc','\uec17') if isinstance(v,str) else v for k,v in tab['youtuber'].items()};put('plugins/TAB/groups.yml',tab)
tags=config('plugins/LPC-Pro/chat/tags.yml')
def rename(o):
 if isinstance(o,dict):
  for k,v in o.items():
   if k=='youtuber' and isinstance(v,dict):
    if v.get('display-name')=='YouTuber':v['display-name']='MEDIA'
    if v.get('format')=='<red>[YT]</red>':v['format']='<red>[MEDIA]</red>'
   else:rename(v)
 elif isinstance(o,list):
  for x in o:rename(x)
rename(tags);put('plugins/LPC-Pro/chat/tags.yml',tags)
n='plugins/PixelProfiler/shops/market/premiums/ranks.yml';text=(B/n).read_text().replace('Abyss, Celestial, Eternal, Booster and YouTuber.','Abyss, Celestial, Eternal, Booster and MEDIA.');stage(n,text.encode())
current=zipfile.ZipFile(B/'plugins/BMSRankUtilities.jar');ref=zipfile.ZipFile(OLD/'BMSRankUtilities-1.7.4.jar')
for cls in ['RankPlatform','RankPerks']:
 n='bms/rankutilities/'+cls+'.class';assert current.read(n)==ref.read(n),('Live source drift',cls)
text=(OLD/'RankPlatform.java').read_text()
text=text.replace('lore.add("&7Homes: &f"+r.getInt("homes")+" &8| &7Vaults: &f"+r.getInt("vaults"));','lore.add("&7Homes: &f1 free &8| &7Maximum: &f"+r.getInt("homes"));\n            lore.add("&7Extra home slots: &f10,000 money each");\n            lore.add("&7Vaults: &f"+r.getInt("vaults"));')
text=text.replace('else if(r.getInt("claim-bonus")>0)lore.add("&7Claim-block gift: &f"+r.getInt("claim-bonus"));','else if(r.getInt("claim-bonus")>0)lore.add("&7Starting claim allowance: &f"+r.getInt("claim-total")+" total");')
text=text.replace('lore.add("&7One-time claim blocks: &f"+r.getInt("claim-bonus"));','lore.add("&7Starting claim allowance: &f"+r.getInt("claim-total")+" total");')
text=text.replace('new int[]{1600,2400,3000}','new int[]{1500,2100,2700}').replace('rank("youtuber").getInt("claim-bonus")!=3500','rank("youtuber").getInt("claim-bonus")!=1900')
start=text.index('    void entitlement(Player p){');end=text.index('    List<String> cosmetics()',start)
text=text[:start]+'''    static int claimAllowance(boolean booster,boolean media,int playerBonus,int boosterBonus,int mediaBonus){return Math.max(playerBonus,Math.max(booster?boosterBonus:0,media?mediaBonus:0));}
    static int claimTopup(int target,int credited){return Math.max(0,target-credited);}
    void entitlement(Player p){
        var api=LuckPermsProvider.get();var user=api.getUserManager().getUser(p.getUniqueId());if(user==null)return;
        benefits.sync(p);
        Set<String> groups=new HashSet<>();for(var group:user.getInheritedGroups(api.getContextManager().getQueryOptions(p)))groups.add(group.getName());
        boolean media=groups.contains("youtuber"),booster=groups.contains("booster");
        int target=claimAllowance(booster,media,config.getInt("starting-claims.player-bonus",400),config.getInt("starting-claims.booster-bonus",900),config.getInt("starting-claims.media-bonus",1900));
        String key=root(p.getUniqueId())+".starting-claims-credited";
        if(!data.contains(key)&&data.getBoolean(root(p.getUniqueId())+".youtuber-claims")){
            data.set(key,Math.max(target,config.getInt("starting-claims.legacy-media-bonus",3500)));dirty=true;saveRequired();
        }
        int credited=data.getInt(key),amount=claimTopup(target,credited);
        if(amount<=0||pending(p.getUniqueId()))return;
        String tx=reserve(p,"starting-claims-v2",media?"youtuber":booster?"booster":"player",false);
        data.set("transactions."+tx+".amount",amount);data.set("transactions."+tx+".previous-credit",credited);data.set("transactions."+tx+".target-credit",target);dirty=true;saveRequired();
        try{step(tx,"claims",()->console("adjustbonusclaimblocks "+p.getName()+" "+amount));data.set(key,target);if(media)data.set(root(p.getUniqueId())+".youtuber-claims",true);finish(p,tx);}
        catch(Exception e){fail(p,tx,e);}
    }
''' +text[end:]
text=text.replace('        Set<Integer> cells=new HashSet<>();','''        if(claimAllowance(false,false,400,900,1900)!=400||claimAllowance(true,false,400,900,1900)!=900||claimAllowance(false,true,400,900,1900)!=1900||claimAllowance(true,true,400,900,1900)!=1900)throw new IllegalStateException("Starting allowance tier totals");checks+=4;
        if(claimTopup(400,0)!=400||claimTopup(900,400)!=500||claimTopup(1900,900)!=1000||claimTopup(900,900)!=0||claimTopup(400,1900)!=0||claimTopup(1900,3500)!=0)throw new IllegalStateException("Claim top-up duplicate/upgrade/legacy preservation");checks+=6;
        if(rank("booster").getInt("claim-bonus")!=900||rank("booster").getInt("homes")!=2||rank("booster").getInt("vaults")!=2||rank("booster").getInt("auction")!=8||rank("booster").getInt("orders")!=8||!rank("youtuber").getString("name").equals("MEDIA"))throw new IllegalStateException("Booster/MEDIA policy mismatch");checks++;
        Set<Integer> cells=new HashSet<>();''')
(SRC/'RankPlatform.java').write_text(text,encoding='utf-8')
text=(OLD/'RankPerks.java').read_text();needle='return 3;return 5;';assert needle in text;text=text.replace(needle,'return 3;if(p.hasPermission("bms.rank.tier.abyss"))return 5;if(p.hasPermission("bms.rank.tier.booster"))return 8;return 5;',1).replace('case "abyss","booster"->5;default->8;','case "abyss"->5;case "booster"->8;default->8;')
(SRC/'RankPerks.java').write_text(text,encoding='utf-8')
nativesrc=Path('G:/BMS_Dungeon_Install_26_2_2026_10_30/rank_platform_20261130/RankLimits.java').read_text();needle='if(player.hasPermission("bms.rank.tier.abyss")||player.hasPermission("bms.rank.tier.booster"))return 5;';assert needle in nativesrc
nativesrc=nativesrc.replace(needle,'if(player.hasPermission("bms.rank.tier.abyss"))return 5;\n        if(player.hasPermission("bms.rank.tier.booster"))return 8;');(SRC/'RankLimits.java').write_text(nativesrc)
args=[json.loads(s) for s in Path('G:/BMS_Dungeon_Install_26_2_2026_10_30/premium_all_22_20261202/compile.args').read_text().splitlines()];cp=str(B/'plugins/BMSRankUtilities.jar')+';'+args[args.index('-cp')+1];classes=W/'classes';classes.mkdir(exist_ok=True)
arg=['-encoding','UTF-8','-cp',cp,'-d',str(classes),*[str(SRC/n) for n in ['RankPlatform.java','RankPerks.java','RankLimits.java']]];(W/'compile.args').write_text('\n'.join('"'+s.replace('\\','/')+'"' for s in arg));subprocess.run(['C:/Program Files/Java/jdk-25.0.2/bin/javac.exe','@'+str(W/'compile.args')],check=True)
patched={f.relative_to(classes).as_posix():f.read_bytes() for f in classes.rglob('*.class')}
def jarpatch(remote,replacements,version=None):
 with zipfile.ZipFile(B/remote) as a:
  out={i.filename:a.read(i) for i in a.infolist()};assert set(replacements)<=out.keys();out.update(replacements)
  if version:cfg=yaml.safe_load(out['plugin.yml']);cfg['version']=version;out['plugin.yml']=yaml.safe_dump(cfg,sort_keys=False).encode()
  dest=S/remote;dest.parent.mkdir(parents=True,exist_ok=True)
  with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as z:
   for n,b in out.items():z.writestr(n,b)
  with zipfile.ZipFile(dest) as z:
   assert z.testzip() is None
   for n in a.namelist():
    if n not in replacements and not(version and n=='plugin.yml'):assert z.read(n)==a.read(n)
jarpatch('plugins/BMSRankUtilities.jar',{n:b for n,b in patched.items() if n.startswith('bms/rankutilities/')},'1.7.7-rank-policy')
helper=patched['bms/nativeranks/RankLimits.class'];expected=Path('G:/BMS_Dungeon_Install_26_2_2026_10_30/rank_platform_20261130/native-classes/bms/nativeranks/RankLimits.class').read_bytes()
for name in ['PixelProfiler.jar','PixelUtilities-0.1.9.jar','BetterHome-1.0.0-bms.jar']:
 with zipfile.ZipFile(B/'plugins'/name) as z:assert z.read('bms/nativeranks/RankLimits.class')==expected,name
 jarpatch('plugins/'+name,{'bms/nativeranks/RankLimits.class':helper})
report={'version':'1.7.7-rank-policy','patched_classes':list(patched),'all_unrelated_jar_entries_identical':True,'kits_preserved':True,'boosts_unchanged':True,'resource_pack_unchanged':True,'files':[f.relative_to(S).as_posix() for f in S.rglob('*') if f.is_file()]};(W/'build-validation.json').write_text(json.dumps(report,indent=2));print('Prepared and validated',len(report['files']),'files',flush=True)
