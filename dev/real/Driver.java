package t;
import java.lang.reflect.*; import java.util.*; import java.net.*;
import org.bukkit.*; import org.bukkit.command.*; import org.bukkit.entity.*; import org.bukkit.inventory.*; import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.craftbukkit.CraftServer; import org.bukkit.craftbukkit.CraftWorld; import org.bukkit.craftbukkit.entity.*;
import net.minecraft.network.*; import net.minecraft.network.protocol.*; import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.*; import net.minecraft.server.network.*; import net.minecraft.world.InteractionHand; import net.minecraft.world.inventory.ContainerInput;
import io.netty.channel.*; import io.netty.channel.embedded.EmbeddedChannel; import com.mojang.authlib.GameProfile;
public class Driver extends JavaPlugin {
  final Map<String,ServerPlayer> fake=new LinkedHashMap<>(); boolean quiet;
  void log(String s){ getLogger().info(s); }
  class Conn extends Connection {
    String n; Conn(String n){ super(PacketFlow.SERVERBOUND); this.n=n; channel=new EmbeddedChannel(new ChannelInboundHandlerAdapter()); address=new InetSocketAddress("127.0.0.1",1); }
    void see(Packet<?> p){ if(p instanceof ClientboundSystemChatPacket c && !quiet) log("CHAT "+n+": "+c.content().getString());
      if(p instanceof ClientboundBundlePacket b) for(var x:b.subPackets()) see(x); }
    @Override public void send(Packet<?> p){ see(p); } @Override public void send(Packet<?> p, ChannelFutureListener l){ see(p); } @Override public void send(Packet<?> p, ChannelFutureListener l, boolean f){ see(p); }
    @Override public boolean isConnected(){ return true; } @Override public void tick(){} @Override public void flushChannel(){}
    @Override public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> i, T l){ try{ for(Field f:Connection.class.getDeclaredFields()) if(f.getType()==PacketListener.class && f.getName().equals("packetListener")){ f.setAccessible(true); f.set(this,l);} }catch(Exception e){ throw new RuntimeException(e);} }
    @Override public void setupOutboundProtocol(ProtocolInfo<?> i){}
  }
  @Override public void onEnable(){ Bukkit.getScheduler().runTaskTimer(this,()->{ for(String q:new ArrayList<>(fake.keySet())){ Player u=pl(q); if(u==null) fake.remove(q); else fake.put(q,((CraftPlayer)u).getHandle()); } for(ServerPlayer p:new ArrayList<>(fake.values())) try{ var L=net.minecraft.server.network.ServerCommonPacketListenerImpl.class; for(Field k:L.getDeclaredFields()) if(k.getName().equals("keepAlivePending")){ k.setAccessible(true); k.set(p.connection,false);} p.connection.tick(); ((ServerLevel)p.level()).getChunkSource().move(p); }catch(Throwable t){ log("TICK "+t); } },1,1); }
  static Object get(Object o,String f)throws Exception{ Class<?> c=o.getClass(); while(c!=null){ try{ Field x=c.getDeclaredField(f); x.setAccessible(true); return x.get(o);}catch(NoSuchFieldException e){ c=c.getSuperclass(); } } throw new NoSuchFieldException(f); }
  static Object call(Object o,String m,Object...a)throws Exception{ Class<?> c=o instanceof Class<?> k?k:o.getClass(); while(c!=null){ for(Method x:c.getDeclaredMethods()) if(x.getName().equals(m)&&x.getParameterCount()==a.length){ x.setAccessible(true); return x.invoke(o instanceof Class<?>?null:o,a);} c=c.getSuperclass(); } throw new NoSuchMethodException(m); }
  Player pl(String n){ return Bukkit.getPlayerExact(n); }
  void join(String n,double x,double z){
    var srv=((CraftServer)Bukkit.getServer()).getServer(); World w=Bukkit.getWorlds().get(0); w.getChunkAt((int)x>>4,(int)z>>4).load();
    GameProfile g=new GameProfile(UUID.nameUUIDFromBytes(("OfflinePlayer:"+n).getBytes()),n); var d0=ClientInformation.createDefault(); ClientInformation ci; try{ var rc=ClientInformation.class.getRecordComponents(); Object[] v=new Object[rc.length]; Class<?>[] ty=new Class<?>[rc.length]; for(int i=0;i<rc.length;i++){ ty[i]=rc[i].getType(); v[i]=ty[i]==int.class?(Object)10:rc[i].getAccessor().invoke(d0);} ci=ClientInformation.class.getConstructor(ty).newInstance(v);}catch(Exception e){ throw new RuntimeException(e);}
    ServerPlayer p=new ServerPlayer(srv,((CraftWorld)w).getHandle(),g,ci); srv.getPlayerList().placeNewPlayer(new Conn(n),p,new CommonListenerCookie(g,0,ci,false)); fake.put(n,p);
    Player b=p.getBukkitEntity(); b.teleport(new Location(w,x+.5,w.getHighestBlockYAt((int)x,(int)z)+1,z+.5)); log("JOINED "+n+" at "+b.getLocation().toVector()); }

  int[] bad(){ int[] n=new int[2]; for(World w:Bukkit.getWorlds()) for(Entity e:w.getEntities()) if(e.getScoreboardTags().contains("random_event")){ n[0]++; if(e.isPersistent()) n[1]++; } return n; }
  @Override public boolean onCommand(CommandSender s,Command c,String l,String[] a){ try{ run(a);}catch(Throwable t){ Throwable r=t instanceof InvocationTargetException&&t.getCause()!=null?t.getCause():t; log("ERR "+r); for(int i=0;i<Math.min(9,r.getStackTrace().length);i++) log("   "+r.getStackTrace()[i]); } return true; }
  final Random rnd=new Random(); final Map<String,Location> spots=new LinkedHashMap<>();
  @SuppressWarnings("unchecked") List<Object> shows()throws Exception{ return (List<Object>)get(plug(),"shows"); }
  Object plug(){ return Bukkit.getPluginManager().getPlugin("RandomEvents"); }
  void run(String[] a)throws Exception{ World w=Bukkit.getWorlds().get(0); switch(a[0]){
    case "join"->join(a[1],Double.parseDouble(a[2]),Double.parseDouble(a[3]));
    case "quit"->{ ServerPlayer p=fake.remove(a[1]); ((CraftServer)Bukkit.getServer()).getServer().getPlayerList().remove(p); log("QUIT "+a[1]); }
    case "do"->pl(a[1]).performCommand(String.join(" ",Arrays.asList(a).subList(2,a.length)));
    case "op"->pl(a[1]).setOp(true); case "gm"->pl(a[1]).setGameMode(GameMode.valueOf(a[2])); case "quiet"->quiet=a[1].equals("on");
    case "count"->{ int[] n=bad(); log("COUNT tagged="+n[0]+" persistent="+n[1]+" shows="+shows().size()); }
    case "spot"->{ // spot 玩家 生態域 ：找到就載入一大片並記住
      var r=w.locateNearestBiome(pl(a[1]).getLocation(),6400,Registry.BIOME.get(NamespacedKey.minecraft(a[2]))); if(r==null){ log("NOBIOME "+a[2]); return; }
      int x=r.getLocation().getBlockX(),z=r.getLocation().getBlockZ(); for(int i=-8;i<=8;i++)for(int j=-8;j<=8;j++){ w.getChunkAt((x>>4)+i,(z>>4)+j).load(); w.addPluginChunkTicket((x>>4)+i,(z>>4)+j,this);} spots.put(a[2],new Location(w,x+.5,w.getHighestBlockYAt(x,z)+1,z+.5)); log("SPOT "+a[2]+" "+spots.get(a[2]).toVector()); }
    case "garden"->{ // 在平原放柵欄、花、燈、農地
      Location g=spots.get("plains"); for(int i=-12;i<=12;i++){ int x=g.getBlockX()+i,z=g.getBlockZ()+7,y=w.getHighestBlockYAt(x,z); w.getBlockAt(x,y+1,z).setType(Material.OAK_FENCE); int z2=g.getBlockZ()-7; y=w.getHighestBlockYAt(x,z2); w.getBlockAt(x,y+1,z2).setType(i%3==0?Material.POPPY:Material.DANDELION,false); if(i%6==0){ y=w.getHighestBlockYAt(x,z2-2); w.getBlockAt(x,y+1,z2-2).setType(Material.LANTERN,false);} } log("GARDEN"); }
    case "cave"->{ Location g=spots.get("plains").clone(); g.setY(-20); for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)for(int k=0;k<4;k++) g.clone().add(i,k,j).getBlock().setType(Material.AIR); spots.put("cave",g); log("CAVE"); }
    case "go"->pl(a[1]).teleport(spots.get(a[2]));
    case "sim"->sim(pl(a[1]),a.length>2?a[2]:null);
    case "npc"->{ Player p=pl(a[1]); Villager v=w.spawn(p.getLocation().add(2,0,0),Villager.class,e->{ e.setAI(false); e.addScoreboardTag(a[2]); if(a.length>3) e.setCustomName(a[3]); }); log("NPC"); }
    case "talk"->{ Player p=pl(a[1]); for(Entity e:p.getNearbyEntities(6,6,6)) if(e instanceof Villager v) log("V "+v.getProfession()+" speaks="+call(get(plug(),"talk"),"speaks",e)); int n=0; for(Entity e:p.getNearbyEntities(6,6,6)) if(e instanceof Villager) { for(int i=0;i<Integer.parseInt(a[2]);i++){ ((Map<?,?>)get(get(plug(),"talk"),"quiet")).clear(); call(get(plug(),"talk"),"clicked",p,e); n++; } break; } log("CLICKED "+n); }
    case "lines"->{ Object t=get(plug(),"talk"); for(int i=0;i<Integer.parseInt(a[1]);i++) log("LINE "+call(t,"line",pl(a[2]).getLocation(),null)); }
    case "storm"->{ w.setStorm(a[1].equals("on")); if(a.length>2) w.setWeatherDuration(Integer.parseInt(a[2])); }
    case "fast"->{ // 讓小動靜馬上到期
      for(Object x:((Map<?,?>)get(get(plug(),"director"),"people")).values()) for(String f:List.of("small","sound")){ Field k=x.getClass().getDeclaredField(f); k.setAccessible(true); k.setLong(x,0);} }
    case "odds"->odds(pl(a[1]),Integer.parseInt(a[2]));
    case "tags"->{ Player p=pl(a[1]); for(Entity e:p.getNearbyEntities(40,20,40)) if(e instanceof LivingEntity&&!(e instanceof Player)&&!e.getScoreboardTags().isEmpty()) log("TAG "+e.getType()+" name="+e.getCustomName()+" "+e.getScoreboardTags()); }
    case "ask"->{ Player p=pl(a[1]); int n=0; for(Entity e:p.getNearbyEntities(40,20,40)) if(e instanceof AbstractVillager){ p.teleport(e.getLocation().add(1.2,0,0)); fake.get(a[1]).connection.handleInteract(new ServerboundInteractPacket(e.getEntityId(),InteractionHand.MAIN_HAND,new net.minecraft.world.phys.Vec3(0,0.3,0),false)); p.closeInventory(); if(++n>=Integer.parseInt(a[2])) break; } log("ASKED "+n); }
    case "dump"->{ // 把正在演的東西的真實變形寫出來，拿去畫圖檢查
      StringBuilder b=new StringBuilder(); for(Object s:shows()) for(Object q:(List<?>)get(s,"puppets")) for(Object o:(List<?>)get(q,"parts")){ Display d=(Display)o; org.bukkit.util.Transformation t=d.getTransformation(); Location L=d.getLocation(); boolean it=d instanceof ItemDisplay;
        org.joml.Matrix4f m=new org.joml.Matrix4f().translate((float)(L.getX()-pl(a[1]).getLocation().getX()),(float)(L.getY()-pl(a[1]).getLocation().getY()),(float)(L.getZ()-pl(a[1]).getLocation().getZ())).rotate(new org.joml.Quaternionf().rotationYXZ((float)Math.toRadians(-L.getYaw()),(float)Math.toRadians(L.getPitch()),0)).translate(t.getTranslation()).rotate(t.getLeftRotation()).scale(t.getScale()).rotate(t.getRightRotation()); if(!it) m.translate(.5f,.5f,.5f); else m.scale(1,1,.06f);
        b.append(it?((ItemDisplay)d).getItemStack().getType().getKey().getKey():((BlockDisplay)d).getBlock().getAsString().replace("minecraft:","")).append(' ').append(d.getBrightness()!=null?1:0); float[] f=m.get(new float[16]); for(float x:f) b.append(' ').append(x); b.append('\n'); }
      World q=pl(a[1]).getWorld(); Location P=pl(a[1]).getLocation(); for(int i=-40;i<=40;i+=1)for(int j=-40;j<=40;j+=1){ int y=q.getHighestBlockYAt(P.getBlockX()+i,P.getBlockZ()+j); Material k=q.getBlockAt(P.getBlockX()+i,y,P.getBlockZ()+j).getType(); b.append("G ").append(P.getBlockX()+i-P.getX()).append(' ').append(y-P.getY()).append(' ').append(P.getBlockZ()+j-P.getZ()).append(' ').append(k.name().toLowerCase()).append('\n'); }
      java.nio.file.Files.writeString(java.nio.file.Path.of(a[2]),b.toString()); log("DUMPED"); }
    case "run"->{ for(int i=0;i<Integer.parseInt(a[1]);i+=2) call(plug(),"tick"); log("RAN"); }
    case "time"->w.setTime(Long.parseLong(a[1]));
    case "cost"->{ long t=0; int n=Integer.parseInt(a[1]); for(int i=0;i<n;i++){ long q=System.nanoTime(); call(plug(),"tick"); t+=System.nanoTime()-q; } log(String.format("COST %.4f ms per 2 ticks, shows=%d tagged=%d",t/1e6/n,shows().size(),bad()[0])); }
    case "far"->pl(a[1]).teleport(new Location(w,Double.parseDouble(a[2]),120,Double.parseDouble(a[3])));
    case "die"->pl(a[1]).setHealth(0);
    case "mem"->{ System.gc(); System.gc(); Runtime r=Runtime.getRuntime(); int e=0; for(World q:Bukkit.getWorlds()) e+=q.getEntities().size(); log("MEM "+(r.totalMemory()-r.freeMemory())/1048576+"MB entities="+e); }
    case "run2"->{ // run2 玩家 地形 速度 次數 前方0或1：在載入好的範圍裡直直跑過去，算每件事有幾秒真的在眼前
      Player p=pl(a[1]); Location o=spots.get(a[2]); double v=Double.parseDouble(a[3]); int n=Integer.parseInt(a[4]); boolean lead=a[5].equals("1"); quiet=true; Map<String,Object> kinds=(Map<String,Object>)get(get(plug(),"library"),"kinds"); Map<String,int[]> sum=new TreeMap<>();
      Object per=((Map<?,?>)get(get(plug(),"director"),"people")).get(p.getUniqueId()); Field fx=per.getClass().getDeclaredField("vx"),fz=per.getClass().getDeclaredField("vz"); fx.setAccessible(true); fz.setAccessible(true);
      for(String size:List.of("big","road","small")){ int[] q=new int[4]; sum.put(size,q); List<Object> ks=new ArrayList<>(); for(Object k:kinds.values()) if(get(k,"size").equals(size)&&!(boolean)call(k,"cave")&&!List.of("air","sound","meteor","arc").contains(get(k,"type"))) ks.add(k);
        for(int i=0;i<n;i++){ Object k=ks.get(i%ks.size()); double g=new Random(i).nextDouble()*6.28,dx=Math.cos(g),dz=Math.sin(g); Location l=o.clone().add(-dx*100,0,-dz*100); l.setY(w.getHighestBlockYAt(l)+3); l.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz))); p.teleport(l); fx.setDouble(per,lead?dx*v:0); fz.setDouble(per,lead?dz*v:0);
          Object s=call(plug(),"begin",call(k,"pick",null,get(plug(),"rng")),p,true); q[0]++; if(s==null) continue; q[1]++; int seen=0;
          for(int t=0;t<200/v*20;t+=2){ l.add(dx*v/10,0,dz*v/10); if(t%10==0){ l.setY(w.getHighestBlockYAt(l)+3); p.teleport(l);} if(!(boolean)call(s,"tick")) break; if(t%20!=0) continue; boolean see=false; for(Object u:(List<?>)get(s,"puppets")){ Location c=(Location)get(u,"at"); double ex=c.getX()-l.getX(),ez=c.getZ()-l.getZ(),d=Math.hypot(ex,ez); if(d<(size.equals("big")?110:size.equals("road")?45:26)&&(ex*dx+ez*dz)/Math.max(1,d)>.35&&(boolean)call(Class.forName("me.qian2.events.Ground",true,plug().getClass().getClassLoader()),"sees",l.clone().add(0,1.6,0),c.getX(),c.getY()+1,c.getZ())){ see=true; break; } } if(see) seen++; }
          if(seen>=2) q[2]++; q[3]+=seen; call(s,"end"); shows().remove(s); } }
      quiet=false; for(var e:sum.entrySet()) log(String.format("NOTICE lead=%s speed=%.1f %s started=%d/%d noticed=%d avgsecs=%.1f",lead,v,e.getKey(),e.getValue()[1],e.getValue()[0],e.getValue()[2],e.getValue()[3]/(double)Math.max(1,e.getValue()[1]))); }
    case "hear"->{ // hear 玩家 次數：每種有聲音來源的，生出來、走過去、站一下、離開，記錄看到幾片、會不會停、會不會收
      Player p=pl(a[1]); Map<String,Object> kinds=(Map<String,Object>)get(get(plug(),"library"),"kinds"); for(Object k:kinds.values()){ if(!List.of("sound","air").contains(get(k,"type"))) continue; String id=(String)get(k,"id"); int ok=0,none=0,parts=0,gone=0,stay=0; double up=0; for(int i=0;i<Integer.parseInt(a[2]);i++){ Location o=null; for(var e:spots.entrySet()) if(e.getKey().equals("cave")==(boolean)call(k,"cave")&&(o==null||rnd.nextInt(3)==0)) o=e.getValue(); p.teleport(o); quiet=true; Object pk=call(k,"pick",null,get(plug(),"rng")); Object s=call(plug(),"begin",pk,p,true); if(s==null){ none++; continue; } ok++; Location c=((Location)get(s,"center")).clone(); if(get(k,"type").equals("air")&&get(s,"at")!=null) c=((Location)get(s,"at")).clone(); int n=(int)call(s,"parts"); parts=Math.max(parts,n); boolean go=true; int t=0;
          if(n>0){ up+=c.getY()-1-w.getHighestBlockYAt(c.getBlockX(),c.getBlockZ(),HeightMap.MOTION_BLOCKING_NO_LEAVES); for(;t<200&&go;t+=2) go=(boolean)call(s,"tick"); p.teleport(c.clone().add(2.5,0,2.5)); for(;t<7000&&go;t+=2) go=(boolean)call(s,"tick"); if(go) stay++; p.teleport(c.clone().add(90,0,0)); for(;t<20000&&go;t+=2) go=(boolean)call(s,"tick"); if(!go) gone++; } call(s,"end"); shows().remove(s); }
        quiet=false; log(String.format("HEAR %s ok=%d none=%d parts=%d stayed=%d left=%d height=%.1f tagged=%d",id,ok,none,parts,stay,gone,up,bad()[0])); } log("HEARDONE"); }
    case "ms"->{ long[] t=((CraftServer)Bukkit.getServer()).getServer().getTickTimesNanos(); double q=0; for(long x:t) q+=x; log(String.format("MS avg=%.3f",q/t.length/1e6)); }
    default->log("?"); } }
  void sim(Player p,String only)throws Exception{ Map<String,Object> kinds=(Map<String,Object>)get(get(plug(),"library"),"kinds"); int ok=0,no=0; quiet=true;
    for(Object k:kinds.values()){ String id=(String)get(k,"id"); if(only!=null&&!id.equals(only)) continue; Collection<String> vs=(Collection<String>)call(k,"variants"); if(vs.isEmpty()) vs=List.of("");
      for(String v:vs){ Object s=null; String where=""; for(var e:spots.entrySet()){ if(e.getKey().equals("cave")!=(boolean)call(k,"cave")) continue; p.teleport(e.getValue()); w(p,(List<String>)get(k,"when")); for(int i=0;i<4&&s==null;i++) s=call(plug(),"begin",call(k,"pick",v,get(plug(),"rng")),p,true); if(s!=null){ where=e.getKey(); break; } }
        if(s==null){ log("NOPLACE "+id+" "+v); no++; continue; }
        int most=0,t=0; double near=1e9; String err=""; try{ while(t<40000){ boolean go=(boolean)call(s,"tick"); t+=2; int n=(int)call(s,"parts"); most=Math.max(most,n); if(!go) break; } }catch(Throwable x){ Throwable r=x instanceof InvocationTargetException?x.getCause():x; err=" ERR "+r+" "+r.getStackTrace()[0]; }
        call(s,"end"); shows().remove(s); int left=bad()[0]; log("SIM "+id+" "+v+" @"+where+" secs="+t/20+" pieces="+most+" left="+left+err); ok++; } }
    quiet=false; log("SIMDONE ok="+ok+" noplace="+no); }
  void w(Player p,List<String> when){ World w=p.getWorld(); long t=when.contains("day")?5000:when.contains("night")?16000:when.contains("dusk")?12200:when.contains("dawn")?23000:5000; w.setTime(t); }
  void odds(Player p,int n)throws Exception{ Object d=get(plug(),"director"); Map<String,Integer> m=new TreeMap<>(); for(String size:List.of("big","road","small","sound")) for(String t:List.of("dawn","day","dusk","night")){ Set<String> seen=new TreeSet<>(); int hit=0,ab=0; for(int i=0;i<n;i++){ Object k=call(d,"choose",size,p,t,Set.of("clear")); if(k==null) continue; hit++; seen.add((String)get(k,"id")); if((boolean)get(k,"absurd")) ab++; } log("ODDS "+size+" "+t+" hit="+hit+"/"+n+" absurd="+ab+" kinds="+seen.size()+" "+seen); } }
}
