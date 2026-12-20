package dev.draftlink;

/** Primary and secondary roles for League queues that use positions. */
final class LeagueRolePreferences {
    static final String[] ROLES={"TOP","JUNGLE","MIDDLE","BOTTOM","UTILITY","FILL"};
    static boolean supported(int queue){return queue==400 || queue==420 || queue==440;}
    static int index(String role){
        for(int i=0;i<ROLES.length;i++)if(ROLES[i].equalsIgnoreCase(role))return i;
        return -1;
    }
    static boolean valid(String first,String second){
        int a=index(first),b=index(second);return a>=0 && b>=0 && a!=b;
    }
    static String[] select(String first,String second,int slot,int choice){
        if(slot<0 || slot>1 || choice<0 || choice>=ROLES.length)throw new IllegalArgumentException();
        int a=index(first),b=index(second);
        if(slot==0){if(choice==b)b=a;a=choice;}
        else {if(choice==a)a=b;b=choice;}
        if(a<0)a=choice==5?0:5;
        if(b<0 || b==a)b=a==5?0:5;
        return new String[]{ROLES[a],ROLES[b]};
    }
    private LeagueRolePreferences(){}
}
