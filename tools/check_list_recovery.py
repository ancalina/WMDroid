#!/usr/bin/env python3
"""Exercise production list loaders with transient provider/package failures."""
import argparse
import subprocess
import tempfile
from pathlib import Path
from check_hourly_updates import method

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jdk', type=Path, required=True)
    args = parser.parse_args()
    modules = (ROOT / 'app/src/main/java/me/ancal/wmdroid/TodayModules.java').read_text()
    programs = (ROOT / 'app/src/main/java/me/ancal/wmdroid/ProgramsPage.java').read_text()
    module_java = r'''import java.util.*;
public class ModuleRecoveryCheck {
static class Module {String authority,pkg="provider";long revision=1;boolean customViews;Module(String a){authority=a;}}
static class Row {Module module;String id,title,detail,activity;int icon,height;Object view;
Row(Module m,String i,String t,String d,int n,String a){this(m,i,t,d,n,a,null,0);}
Row(Module m,String i,String t,String d,int n,String a,Object v,int h){module=m;id=i;title=t;detail=d;icon=n;activity=a;view=v;height=h;}}
static class Uri {String authority;Uri(String a){authority=a;}Uri buildUpon(){return this;}Uri appendQueryParameter(String k,String v){return this;}Uri build(){return this;}}
static class TodayContract {static String[] COLUMNS={"id","title","detail","icon","activity"};static int MAX_ROWS=20;static Uri rows(String a){return new Uri(a);}}
static class Cursor implements AutoCloseable {String[] ids;int index=-1,failAfter=-1;boolean closed;Cursor(String... ids){this.ids=ids;}int getColumnIndexOrThrow(String c){return Arrays.asList(TodayContract.COLUMNS).indexOf(c);}boolean moveToNext(){if(failAfter>=0&&index+1==failAfter)throw new IllegalStateException("provider died");return ++index<ids.length;}int getInt(int c){return 0;}public void close(){closed=true;}}
static String text(Cursor c,int column){return column==0||column==1?c.ids[c.index]:"";}
static class Query {String language="en";Map<String,Cursor> results=new HashMap<>();boolean canceled;boolean isCanceled(){return canceled;}Cursor query(Object resolver,Uri uri){return results.get(uri.authority);}}
static class Context {Object getContentResolver(){return this;}}
static class Jobs {void post(Runnable r){r.run();}Object submit(Runnable r){r.run();return new Object();}}
Context context=new Context();Jobs main=new Jobs(),widgets=new Jobs();Object pendingWidget;boolean stopped;int generation=1;List<Row> latest;
void deliver(List<Row> rows,int ticket,Query q){latest=new ArrayList<>(rows);}void deliver(List<Row> rows,int ticket,Query q,boolean persist){deliver(rows,ticket,q);}void enrich(List<Row> rows,int ticket,Query q){}
LOAD
static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
static Row row(Module m,String id){return new Row(m,id,id,"",0,"");}
static String ids(List<Row> rows){String s="";for(Row r:rows)s+=r.id+",";return s;}
public static void main(String[] args){
Module a=new Module("a"),b=new Module("b");List<Row> cached=Arrays.asList(row(a,"old-a"),row(b,"old-b"));ModuleRecoveryCheck host=new ModuleRecoveryCheck();
Query q=new Query();q.results.put("b",new Cursor("new-b"));host.load(Arrays.asList(a,b),cached,1,q);check(ids(host.latest).equals("old-a,new-b,"),"null result retains only that provider");
q=new Query();Cursor failed=new Cursor("partial-a","bad");failed.failAfter=1;q.results.put("a",failed);q.results.put("b",new Cursor("new-b"));host.load(Arrays.asList(a,b),cached,1,q);check(ids(host.latest).equals("old-a,new-b,")&&failed.closed,"partial failure retains complete old batch and closes cursor");
q=new Query();q.results.put("a",new Cursor());q.results.put("b",new Cursor("new-b"));host.load(Arrays.asList(a,b),cached,1,q);check(ids(host.latest).equals("new-b,"),"successful empty result removes old rows");
q=new Query();q.results.put("b",new Cursor("new-b"));host.load(Arrays.asList(b),cached,1,q);check(ids(host.latest).equals("new-b,"),"removed provider never retained");
a=new Module("a");a.revision=2;q.results.put("b",new Cursor("new-b"));host.load(Arrays.asList(a,b),cached,1,q);check(ids(host.latest).equals("new-b,"),"updated provider cannot reuse stale revision");
System.out.println("PASS provider null/partial failure, empty success, removed provider, revision change and cursor closure");
}}
'''.replace('LOAD', method(modules, '    private void load(List<Module>'))
    programs_java = r'''import java.util.*;import java.util.concurrent.*;
public class ProgramRecoveryCheck {
static class App {String name;App(String n){name=n;}}
static class Cache {int revision=1;Locale locale=Locale.US;List<App> apps=new ArrayList<>();boolean ready=true;}
static class Worker {List<Runnable> jobs=new ArrayList<>();Object submit(Runnable r){jobs.add(r);return r;}void run(){jobs.remove(0).run();}}
static class Ui {void post(Runnable r){r.run();}}
static class UiLanguage {static Locale locale(Object context){return Locale.US;}}
static class RetroSurface {void cancel(){}void replay(boolean b){}}
int generation=1;boolean loaded=true,attached=true,fail;Object listTask,packages;Cache cache=new Cache();Worker worker=new Worker();Ui ui=new Ui();List<App> shown;boolean reset;String error;
Object getContext(){return this;}RetroSurface presentationSurface(){return null;}
List<App> readApps(Object pm,Locale locale){if(fail)throw new IllegalStateException("package manager unavailable");return new ArrayList<>(Arrays.asList(new App("new")));}
List<App> orderApps(List<App> apps,Locale locale){return apps;}void notice(String s){error=s;}void replaceApps(List<App> apps){shown=new ArrayList<>(apps);}void filter(boolean b){reset=b;}
LOAD
INSTALL
static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
public static void main(String[] args){
ProgramRecoveryCheck h=new ProgramRecoveryCheck();h.cache.apps.add(new App("old"));h.fail=true;h.loadApps();h.worker.run();check(h.shown.size()==1&&h.shown.get(0).name.equals("old")&&h.loaded&&!h.reset&&h.error!=null,"failure preserves cache and scroll state");
h.fail=false;h.loadApps();h.worker.run();check(h.shown.get(0).name.equals("new")&&!h.reset,"recovery updates existing list without reset");
h=new ProgramRecoveryCheck();h.loaded=false;h.fail=true;h.loadApps();h.worker.run();check(h.shown.isEmpty()&&!h.loaded,"first failure does not mark empty cache loaded");
h=new ProgramRecoveryCheck();h.loadApps();h.generation++;h.worker.run();check(h.shown==null,"stale list result discarded");
System.out.println("PASS program cache retention, retry, first-load failure, scroll preservation and stale-result gate");
}}
'''.replace('LOAD', method(programs, '    private void loadApps(){')).replace('INSTALL', method(programs, '    private void installApps(List<App> result,String error,boolean resetScroll){'))
    discovery_java = r'''import java.util.*;
public class DiscoveryRecoveryCheck {
static class Build {static class VERSION {static int SDK_INT=31;}}
static class Intent {Intent(String action){}}
static class Meta {int getInt(String key,int fallback){return 1;}}
static class ProviderInfo {boolean enabled=true,exported=true,badLabel;String authority,readPermission;Meta metaData=new Meta();ProviderInfo(String a){authority=a;}}
static class ResolveInfo {ProviderInfo providerInfo;ResolveInfo(ProviderInfo p){providerInfo=p;}}
static class PackageManager {static int GET_META_DATA=1;boolean fail,empty;ProviderInfo provider=new ProviderInfo("test");
List<ResolveInfo> queryIntentContentProviders(Intent i,int flags){if(fail)throw new IllegalStateException("package manager unavailable");return empty?Collections.emptyList():Arrays.asList(new ResolveInfo(provider));}
List<ProviderInfo> queryContentProviders(String process,int uid,int flags){if(fail)throw new IllegalStateException("package manager unavailable");return empty?null:Arrays.asList(provider);}}
static class Module {String authority,label;Module(ProviderInfo p,PackageManager pm){if(p.badLabel)throw new IllegalStateException("package removed while loading label");authority=p.authority;label=authority;}}
static class Row {}
static class Uri {String authority;Uri(String a){authority=a;}}
static class TodayContract {static String DISCOVER="discover",VERSION_META="version";static int VERSION=1;static Uri rows(String a){return new Uri(a);}}
static class Resolver {int clears,registrations;void unregisterContentObserver(Object o){clears++;}void registerContentObserver(Uri u,boolean b,Object o){registrations++;}}
static class Prefs {boolean enabled=true;boolean getBoolean(String key,boolean fallback){return enabled;}}
static class Context {static int MODE_PRIVATE=0;PackageManager pm=new PackageManager();Resolver resolver=new Resolver();Prefs prefs=new Prefs();PackageManager getPackageManager(){return pm;}Resolver getContentResolver(){return resolver;}Prefs getSharedPreferences(String name,int mode){return prefs;}}
static class UiLanguage {static String language(Context c){return "en";}}
static class Query {boolean canceled;Query(String language){}boolean isCanceled(){return canceled;}}
static class ModernQuery extends Query {ModernQuery(String language){super(language);}}
static class Jobs {List<Runnable> jobs=new ArrayList<>();Object submit(Runnable r){jobs.add(r);return r;}void post(Runnable r){jobs.add(r);}void drain(){while(!jobs.isEmpty())jobs.remove(0).run();}}
Context context=new Context();Jobs io=new Jobs(),main=new Jobs();Object pending,observer=new Object();Query signal;boolean stopped;int generation,notices,loads;List<Uri> observed=new ArrayList<>();List<Row> latest=new ArrayList<>(Arrays.asList(new Row()));List<Module> found,selected;
java.util.function.Consumer<List<Module>> providersChanged=modules->{notices++;found=modules;};
void cancel(){if(signal!=null)signal.canceled=true;}
void load(List<Module> modules,List<Row> retained,int ticket,Query signal){loads++;selected=modules;if(modules.isEmpty())latest=Collections.emptyList();}
DISCOVER
REFRESH
void drain(){io.drain();main.drain();io.drain();}
static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
static DiscoveryRecoveryCheck fresh(){DiscoveryRecoveryCheck h=new DiscoveryRecoveryCheck();h.observed.add(new Uri("test"));return h;}
public static void main(String[] args){
for(int api:new int[]{14,16,19,31,35}){
 Build.VERSION.SDK_INT=api;DiscoveryRecoveryCheck h=fresh();h.context.pm.fail=true;h.refresh();h.drain();check(h.notices==0&&h.loads==0&&h.latest.size()==1&&h.observed.size()==1&&h.context.resolver.clears==0,"discovery failure preserves rows, settings and observers API"+api);
 h.context.pm.fail=false;h.refresh();h.drain();check(h.notices==1&&h.loads==1&&h.found.size()==1&&h.selected.size()==1&&h.context.resolver.registrations==1,"successful retry API"+api);
 h.context.pm.empty=true;h.refresh();h.drain();check(h.found.isEmpty()&&h.latest.isEmpty()&&h.observed.isEmpty(),"successful empty discovery removes old providers API"+api);
 h=fresh();h.context.pm.provider.badLabel=true;h.refresh();h.drain();check(h.notices==0&&h.loads==0&&h.latest.size()==1,"metadata failure preserves old snapshot API"+api);
 h=fresh();h.context.prefs.enabled=false;h.refresh();h.drain();check(h.found.size()==1&&h.selected.isEmpty()&&h.latest.isEmpty(),"opt-out respected API"+api);
 h=fresh();h.refresh();h.io.drain();h.generation++;h.main.drain();check(h.notices==0&&h.loads==0&&h.context.resolver.clears==0,"stale discovery cannot replace current state API"+api);
}
System.out.println("PASS API14-35 discovery failure, retry, empty success, metadata failure, opt-out and stale callback");
}}
'''.replace('DISCOVER\n', method(modules, '    static List<Module> discover(Context c){') + '\n').replace('REFRESH\n', method(modules, '    void refresh(){') + '\n')
    with tempfile.TemporaryDirectory() as directory:
        root = Path(directory)
        for name, java in [('ModuleRecoveryCheck', module_java), ('ProgramRecoveryCheck', programs_java), ('DiscoveryRecoveryCheck', discovery_java)]:
            source = root / (name + '.java')
            source.write_text(java)
            subprocess.run([str(args.jdk / 'bin/javac'), '-d', str(root), str(source)], check=True)
            subprocess.run([str(args.jdk / 'bin/java'), '-cp', str(root), name], check=True)


if __name__ == '__main__':
    main()
