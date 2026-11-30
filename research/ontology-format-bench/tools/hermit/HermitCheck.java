// DL cross-check of the T3 gold (MITHRIL-2910): for every case directory
// entry <id>.ofn (the item's ontology in OWL Functional-Style, written by the
// bench's own ofb.ofn writer) and <id>.query.ofn (an ontology holding only the
// query axiom), report whether HermiT finds the ontology consistent and the
// query axiom entailed. Output: one TSV line per case, `id<TAB>consistent<TAB>entailed`.
//
// Run (tools/hermit/run.sh does all of this):
//   java -cp "$(cat hermit.cp)" HermitCheck.java <case-dir> > results.tsv
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

public class HermitCheck {
  public static void main(String[] args) throws Exception {
    File dir = new File(args[0]);
    File[] files = dir.listFiles((d, n) -> n.endsWith(".ofn") && !n.endsWith(".query.ofn"));
    Arrays.sort(files);
    for (File f : files) {
      String id = f.getName().substring(0, f.getName().length() - 4);
      String onto = Files.readString(f.toPath());
      String query = Files.readString(new File(dir, id + ".query.ofn").toPath());
      OWLOntologyManager m = OWLManager.createOWLOntologyManager();
      OWLOntology o = m.loadOntologyFromOntologyDocument(new StringDocumentSource(onto));
      OWLOntology q = OWLManager.createOWLOntologyManager()
          .loadOntologyFromOntologyDocument(new StringDocumentSource(query));
      OWLReasoner r = new ReasonerFactory().createReasoner(o);
      boolean consistent = r.isConsistent();
      boolean entailed = true;
      int n = 0;
      for (OWLAxiom ax : q.getLogicalAxioms()) {
        n++;
        if (!r.isEntailed(ax)) entailed = false;
      }
      if (n != 1) throw new IllegalStateException(id + ": expected one query axiom, got " + n);
      System.out.println(id + "\t" + consistent + "\t" + entailed);
      r.dispose();
    }
  }
}
