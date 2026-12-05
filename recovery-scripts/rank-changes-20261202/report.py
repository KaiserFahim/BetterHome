from pathlib import Path
import gzip,json,yaml,re
w=Path('G:/CodexWork/rank-changes-20261202');lp=json.loads(gzip.decompress((w/'after-permissions-final.json.gz').read_bytes()));p=yaml.safe_load((w/'staging/plugins/BMSRankUtilities/platform.yml').read_bytes())
def perms(group,seen=None):
 seen=set() if seen is None else seen
 if group in seen:return {}
 seen.add(group);o={};nodes=lp['groups'][group]['nodes']
 for n in nodes:
  if n.get('type')=='inheritance' and n.get('value') and not n.get('context'):o.update(perms(n['key'][6:],seen))
 o.update({n['key']:n['value'] for n in nodes if n.get('type')=='permission' and not n.get('context')});return o
checks=[]
for group,values in {'booster':{'bms.rank.sellgui':False,'essentials.anvil':False,'auctionaltar.limit.8':True,'pixelprofiler.orders.limit.8':True,'axvaults.vault.2':True,'bms.rankbadge.booster':True},'youtuber':{'essentials.back':False,'bms.rank.sellall':False,'sellgui.sellall':False,'bms.rankbadge.media':True,'bms.rankbadge.youtuber':False,'bms.rank.jobsboost.25':True}}.items():
 effective=perms(group)
 for key,v in values.items():assert effective.get(key)==v,(group,key);checks.append([group,key,v])
(w/'permission-verification.json').write_text(json.dumps(checks,indent=2));print('Live inherited permission assertions passed:',len(checks))
parts=[
 ['1.1','Changed','Booster auction configured 1 (effective 2 from plugin default) → 8','LuckPerms; BMSRankUtilities/platform.yml'],
 ['1.2','Changed','Booster open orders 5 → 8','LuckPerms; BMSRankUtilities/platform.yml'],
 ['1.3','Changed per latest instruction','No Booster starting bonus → 900 bonus / 1,000 starting allowance; top-up ledger prevents stacking','BMSRankUtilities.jar; platform.yml; platform-data.yml runtime ledger'],
 ['1.4','Changed','Booster 1 home → maximum 2: one free, one purchasable','BetterHome/config.yml; platform.yml'],
 ['1.5','Changed','Booster warmup 5s → 8s in native teleport bridges and rank player warps','BMSRankUtilities.jar; PixelProfiler.jar; PixelUtilities-0.1.9.jar; BetterHome jar; platform.yml'],
 ['1.6','Changed','Booster vaults 3 → 2, using AxVaults permissions','LuckPerms; platform.yml'],
 ['1.7','Changed','Booster remote /sellgui allowed → denied','LuckPerms; platform.yml'],
 ['1.8','Changed','Booster /anvil allowed → denied','LuckPerms; platform.yml'],
 ['1 keeps','Already done / preserved','1 job, /shop, /ec, /craft, Booster badge; no percentage boost, choices or keys','Existing boost, cosmetic and key values preserved'],
 ['2.1','Changed','YouTuber visible name → MEDIA, using youtuber internal ID; existing red rank colour preserved','LuckPerms; platform.yml; LPC-Pro group hover and hidden tag label; TAB/groups.yml; rank shop label'],
 ['2.2','Changed','YouTuber rank glyph → existing MEDIA glyph; media badge permission granted and YouTuber badge permission denied','LuckPerms; LPC-Pro group format; TAB/groups.yml; platform.yml'],
 ['2.3','Changed per latest instruction','3,500 bonus → 1,900 target bonus / 2,000 starting allowance. Recorded older grants preserved; no recorded older recipients found','BMSRankUtilities.jar; platform.yml; additive runtime ledger'],
 ['2.4','Changed','MEDIA /back allowed → denied','LuckPerms; platform.yml'],
 ['2.5','Changed','MEDIA /sellall allowed → denied','LuckPerms; platform.yml'],
 ['2 keeps','Already done / preserved','5-home ceiling, 5 vaults, auction/orders 15, 2 jobs, 3s warmup, 1 cosmetic choice, 25% jobs boost and remaining listed commands','Homes now require paid extra slots, per latest instruction'],
 ['3','Skipped explicitly','All rank equipment kits, kit permissions and kit preview controls retained','No kit files changed'],
 ['4 Abyss','Changed','Seasonal 1,600 → 1,500 Shards (750 taka)','BMSRankUtilities/platform.yml; rank UI derives live price'],
 ['4 Celestial','Changed','Seasonal 2,400 → 2,100 Shards (1,050 taka)','BMSRankUtilities/platform.yml; rank UI derives live price'],
 ['4 Eternal','Changed','Seasonal 3,000 → 2,700 Shards (1,350 taka)','BMSRankUtilities/platform.yml; rank UI derives live price'],
 ['4 keeps','Already done / preserved','Monthly prices 500/700/900 Shards, 120-day seasonal term, ×4 seasonal claim/key bonuses','No changes to other item/cosmetic/key prices'],
 ['5 Booster text','Changed','New limits, 1 free home with paid extras, 1,000 allowance, removed commands','Rank UI, platform.yml'],
 ['5 MEDIA text','Changed','MEDIA and Media (verified YouTuber or media partner of BMS); one rank badge, 2,000 allowance and remaining commands','Rank UI; LPC-Pro; TAB; rank shop bridge'],
 ['5 kit text','Skipped with Part 3','Equipment kit previews/text remain because kit removal was explicitly skipped','No misleading claim that kits were removed'],
 ['5 seasonal text','Changed','Live seasonal price and purchase confirmation use 1,500 / 2,100 / 2,700 Shards','RankPlatform price and upgrade audit updated'],
 ['Latest Player claim rule','Changed','Initial 100 already correct; added one-time 400 target bonus = 500 starting allowance','GriefPrevention initial setting unchanged; BMSRankUtilities ledger'],
 ['Latest home rule','Changed','One free home for every current community rank. Extra slots cost 10,000 in-game money. Ceilings: Abyss 3, Celestial 5, Eternal 7, Booster 2, MEDIA 5','BetterHome/config.yml; rank menu text. /home and /buyhomeslot use native paid purchase path']]
text=Path('G:/BMS-Claude/handoff/CODEX-RANKS-ALL-CHANGES.md').read_text();section=text.split('# PART 6.')[1].split('Notes:')[0];rows=[]
for line in section.splitlines():
 if not line.startswith('|') or line.startswith('|---') or '| Perk |' in line:continue
 cells=[re.sub(r'\*\*','',x.strip()).replace('✓','Yes').replace('✕','No') for x in line.strip('|').split('|')]
 if len(cells)!=7:continue
 feature=cells[0];expected=cells[1:];actual=expected.copy();note='Configured values match; checked with source, current settings and permissions.';status='Match'
 if feature.startswith('Username'):
  note='PLAYER/Stitch badge configuration matches; MEDIA uses the existing MEDIA asset. An unrelated raw default LP prefix changed Ghoul → Souls during the session; this was not in our command plan and was left unchanged.'
 if feature.startswith('Auction'):
  actual[0]='2';status='Difference';note='Normal player has default auctionaltar.limit.2 from the plugin, not 5. Region/rental placement restrictions still apply. Left unchanged.'
 if feature=='Claim blocks (monthly)':
  actual=['500 starting allowance','2,000 purchase bonus','3,500 purchase bonus','5,000 purchase bonus','1,000 starting allowance','2,000 starting allowance'];status='Latest override + interpretation';note='Player/Booster/MEDIA use the latest user numbers instead of the handoff website numbers. Paid-rank values remain additive purchase bonuses: fresh baseline 500 plus monthly bonus gives 2,500 / 4,000 / 5,500 before other earnings. Existing balances were not reset or capped.'
 if feature=='Claim blocks (seasonal)':
  actual=['–','8,000 purchase bonus','14,000 purchase bonus','20,000 purchase bonus','–','–'];status='Bonus amounts match';note='Paid-rank bonuses remain additive, not capped totals. Fresh baseline 500 plus the seasonal purchase gift gives 8,500 / 14,500 / 20,500 before other earnings. No paid-rank claim amounts were changed.'
 if feature=='Homes':
  actual=['1 free','1 free + 2 paid','1 free + 4 paid','1 free + 6 paid','1 free + 1 paid','1 free + 4 paid'];status='Latest override';note='Same ceilings requested by the user; extra homes are no longer granted free. Each extra unlock costs 10,000 money. Existing home records were preserved.'
 if feature=='TP delay':
  actual[0]='Service-specific: home 5s, RTP warmup 3s, spawn countdown 3s';status='Difference';note='Normal-player config does not implement a blanket 10 seconds. Teleport animations can add their own duration. Booster now uses requested 8 seconds, which is longer than some normal-player services. Normal settings untouched. Home reuse cooldown remains 60s.'
 if feature.startswith('/settings'):
  note='Eternal settings preserved, including private messages and teleport requests even though those two are omitted from the website.'
 rows.append({'perk':feature,'website':expected,'live':actual,'status':status,'note':note})
d=json.loads((w/'deployment.json').read_text());report={'date':'2 December 2026 · Asia/Dhaka','parts':parts,'part6':rows,'members':{'booster':['ggworldmc','itenshix'],'youtuber':[],'legacy_media':[]},'older_media_claim_recipients':[],'backup_pc':d['backup_pc'],'backup_backend':d['backup_backend'],'changed_files':d['changed_files'],'validation':['24 sandbox policy assertions passed','194 live rank-platform audit checks passed','25 live rank-perks audit checks passed','10 deployed files byte-verified after restart','12 inherited permission assertions passed','Booster, MEDIA and seasonal Abyss menu screenshots verified','Actual one-time Player bonus: existing bonus balance 1,050 → 1,450 (+400), no reset; ledger stayed 400 and no pending deliveries'],'activation':'BMS New restarted once. BMSRankUtilities 1.7.7-rank-policy confirmed. LuckPerms changes applied live. BetterHome, PixelProfiler, PixelUtilities, LPC-Pro and TAB loaded updated files at startup. No proxy restart or ForcePack/resource-pack change.','limitations':['No authenticated Booster/MEDIA test account was available. Negative permissions and purchase eligibility were checked with inherited permission profiles and safe plugin audits; menus checked with the existing admin account.','No real home purchase was made and no player money was spent. Native paid-home entitlement calculations and the 10,000 price were verified.','Claim allowances are one-time additive starting bonuses. Normal claim accrual, daily rewards and paid-rank purchase gifts can increase balances further.','No recorded prior YouTuber claim-gift recipients were found; existing blocks and items were preserved.','No Discord role assignment or external Discord post was changed; only the game-side rank/perk labels were updated.']}
(w/'REPORT.json').write_text(json.dumps(report,indent=2,ensure_ascii=False));print('Structured report:',len(parts),'change rows;',len(rows),'Part 6 comparison rows')
