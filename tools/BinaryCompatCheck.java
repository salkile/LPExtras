import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.constantpool.FieldRefEntry;
import java.lang.classfile.constantpool.InterfaceMethodRefEntry;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.constantpool.MethodRefEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.lang.reflect.AccessFlag;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Verificador de compatibilidade binária do LPExtras.
 * Lê o bytecode do plugin e confirma que TODA classe, método e campo externo referenciado
 * existe na API de uma versão específica do Paper (e com o mesmo tipo: classe vs interface).
 *
 * Uso: java tools/BinaryCompatCheck.java plugin.jar classpath(separado por :)
 */
public class BinaryCompatCheck {

    /** Classes que o plugin só carrega quando o recurso existe (verificado em tempo de execução). */
    static final Map<String, String> GUARDED = Map.of(
            "dev/lpextras/gui/DialogRenderer", "Dialog API (carregada só se existir; senão menus de baú)",
            "dev/lpextras/hook/PapiExpansion", "PlaceholderAPI (carregada só se o plugin estiver instalado)");

    static final Map<String, byte[]> cp = new HashMap<>();
    static final Map<String, ClassModel> cache = new HashMap<>();

    public static void main(String[] args) throws Exception {
        for (String path : args[1].split(":")) {
            if (!path.endsWith(".jar")) continue;
            try (JarFile jf = new JarFile(path)) {
                for (Enumeration<JarEntry> e = jf.entries(); e.hasMoreElements(); ) {
                    JarEntry je = e.nextElement();
                    if (!je.getName().endsWith(".class")) continue;
                    String n = je.getName().substring(0, je.getName().length() - 6);
                    if (n.startsWith("META-INF/versions/")) continue;
                    try (InputStream in = jf.getInputStream(je)) {
                        cp.putIfAbsent(n, in.readAllBytes());
                    }
                }
            }
        }
        Map<String, byte[]> plugin = new HashMap<>();
        try (JarFile jf = new JarFile(args[0])) {
            for (Enumeration<JarEntry> e = jf.entries(); e.hasMoreElements(); ) {
                JarEntry je = e.nextElement();
                if (!je.getName().endsWith(".class")) continue;
                try (InputStream in = jf.getInputStream(je)) {
                    plugin.put(je.getName().substring(0, je.getName().length() - 6), in.readAllBytes());
                }
            }
        }
        TreeMap<String, Set<String>> problems = new TreeMap<>();
        TreeMap<String, Set<String>> guardedProblems = new TreeMap<>();
        int checked = 0;
        for (Map.Entry<String, byte[]> e : plugin.entrySet()) {
            String owner = e.getKey();
            String outer = owner.contains("$") ? owner.substring(0, owner.indexOf('$')) : owner;
            ClassModel cm = ClassFile.of().parse(e.getValue());
            for (PoolEntry pe : cm.constantPool()) {
                String issue = null;
                if (pe instanceof ClassEntry ce) {
                    String n = ce.asInternalName();
                    if (n.startsWith("[")) n = n.replaceAll("^\\[+L?", "").replace(";", "");
                    if (external(n) && n.contains("/")) {
                        checked++;
                        if (load(n) == null) issue = "classe ausente: " + n;
                    }
                } else if (pe instanceof MemberRefEntry mr) {
                    String o = mr.owner().asInternalName();
                    if (o.startsWith("[") || !external(o)) continue;
                    checked++;
                    ClassModel ocm = load(o);
                    String name = mr.nameAndType().name().stringValue();
                    String desc = mr.nameAndType().type().stringValue();
                    if (ocm == null) issue = "classe ausente: " + o;
                    else {
                        boolean isIface = ocm.flags().has(AccessFlag.INTERFACE);
                        if (mr instanceof MethodRefEntry && isIface) issue = "tipo mudou (agora é interface): " + o + "." + name + desc;
                        else if (mr instanceof InterfaceMethodRefEntry && !isIface) issue = "tipo mudou (não é mais interface): " + o + "." + name + desc;
                        else if (mr instanceof FieldRefEntry) {
                            if (!hasField(o, name, desc)) issue = "campo ausente: " + o + "." + name + " " + desc;
                        } else if (!hasMethod(o, name, desc)) issue = "método ausente: " + o + "." + name + desc;
                    }
                }
                if (issue != null) {
                    (GUARDED.containsKey(outer) && System.getProperty("strict") == null ? guardedProblems : problems).computeIfAbsent(issue, k -> new TreeSet<>()).add(owner.replace('/', '.'));
                }
            }
        }
        System.out.println("  referências externas verificadas: " + checked);
        if (problems.isEmpty()) System.out.println("  RESULTADO: COMPATÍVEL (nenhuma referência quebrada fora das áreas protegidas)");
        else {
            System.out.println("  RESULTADO: " + problems.size() + " PROBLEMA(S):");
            problems.forEach((k, v) -> System.out.println("    ✖ " + k + "   <- " + v));
        }
        if (!guardedProblems.isEmpty()) {
            Set<String> areas = new TreeSet<>();
            guardedProblems.values().forEach(s -> s.forEach(c -> {
                String outer = c.replace('.', '/');
                if (outer.contains("$")) outer = outer.substring(0, outer.indexOf('$'));
                areas.add(GUARDED.get(outer));
            }));
            System.out.println("  (ok) " + guardedProblems.size() + " referência(s) ausente(s) em áreas protegidas: " + areas);
        }
        System.exit(problems.isEmpty() ? 0 : 1);
    }

    static boolean external(String n) {
        return !n.startsWith("dev/lpextras/") && !n.startsWith("java/") && !n.startsWith("javax/")
                && !n.startsWith("jdk/") && !n.startsWith("sun/");
    }

    static ClassModel load(String n) {
        if (cache.containsKey(n)) return cache.get(n);
        byte[] b = cp.get(n);
        ClassModel cm = null;
        if (b != null) cm = ClassFile.of().parse(b);
        else {
            // classes do JDK (ex.: java/lang/Object) via ClassLoader do sistema
            try (InputStream in = ClassLoader.getSystemResourceAsStream(n + ".class")) {
                if (in != null) cm = ClassFile.of().parse(in.readAllBytes());
            } catch (IOException ignored) { }
        }
        cache.put(n, cm);
        return cm;
    }

    static boolean hasMethod(String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            ClassModel cm = load(c);
            if (cm == null) continue;
            for (MethodModel m : cm.methods()) {
                if (m.methodName().stringValue().equals(name)) {
                    if (m.methodType().stringValue().equals(desc)) return true;
                    // métodos polimórficos de assinatura (MethodHandle.invoke etc.)
                    if (m.flags().has(AccessFlag.NATIVE) && m.flags().has(AccessFlag.VARARGS)) return true;
                }
            }
            cm.superclass().ifPresent(s -> q.add(s.asInternalName()));
            cm.interfaces().forEach(i -> q.add(i.asInternalName()));
            if (cm.flags().has(AccessFlag.INTERFACE)) q.add("java/lang/Object");
        }
        return false;
    }

    static boolean hasField(String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            ClassModel cm = load(c);
            if (cm == null) continue;
            for (FieldModel f : cm.fields()) {
                if (f.fieldName().stringValue().equals(name) && f.fieldType().stringValue().equals(desc)) return true;
            }
            cm.superclass().ifPresent(s -> q.add(s.asInternalName()));
            cm.interfaces().forEach(i -> q.add(i.asInternalName()));
        }
        return false;
    }
}
