const {chromium}=require('playwright');(async()=>{const b=await chromium.launch();const pg=await b.newPage({viewport:{width:1320,height:900},deviceScaleFactor:1});
for(const k of ['D','E','F','G']){await pg.goto('file://'+process.cwd()+'/opt_'+k+'.html');await pg.waitForTimeout(500);await pg.screenshot({path:'channel_design_'+k+'.png',fullPage:true})}await b.close()})();
