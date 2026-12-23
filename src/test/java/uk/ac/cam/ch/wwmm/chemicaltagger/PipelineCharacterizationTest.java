package uk.ac.cam.ch.wwmm.chemicaltagger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import nu.xom.Document;

import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.Test;

import uk.ac.cam.ch.wwmm.chemicaltagger.pregenerated.ChemicalChunkerLexer;
import uk.ac.cam.ch.wwmm.chemicaltagger.pregenerated.ChemicalChunkerParser;
import uk.ac.cam.ch.wwmm.oscar.document.Token;

/**
 * Characterization tests for the tagging pipeline and the generated ANTLR classes.
 */
public class PipelineCharacterizationTest {

	@Test
	public void regexTaggerTagsWhiteSpaceTokens() {
		String s = "The mixture was stirred for 2 hours .";
		List<Token> tokens = new WhiteSpaceTokeniser().tokenise(s);
		List<String> tags = new RegexTagger().runTagger(tokens, s);
		assertEquals(Arrays.asList("DT-THE", "NN-MIXTURE", "nil", "VB-STIR", "IN-FOR", "CD", "NN-TIME", "STOP"), tags);
	}

	@Test
	public void oscarTokeniserSplitsPunctuation() {
		List<Token> tokens = new OscarTokeniser().tokenise("Add 5 mL of NaCl (10 mg) to the flask.");
		List<String> out = new ArrayList<String>();
		for (Token t : tokens) {
			out.add(t.getSurface());
		}
		assertEquals(Arrays.asList("Add", "5", "mL", "of", "NaCl", "(", "10", "mg", ")", "to", "the", "flask", "."), out);
	}

	@Test
	public void posTaggerCombinedTags() {
		POSContainer pc = ChemistryPOSTagger.getDefaultInstance().runTaggers("The solution was stirred at 25 C for 2 h .");
		assertEquals("DT-THE The NN-CHEMENTITY solution VBD was VB-STIR stirred IN at CD 25 NNP C IN-FOR for CD 2 NN-TIME h STOP .",
				pc.getTokenTagTupleAsString());
	}

	@Test
	public void recombineTokensLeavesSimpleSentenceUnchanged() {
		POSContainer pc = ChemistryPOSTagger.getDefaultInstance().runTaggers("The solution was stirred for 2 h .");
		String before = pc.getTokenTagTupleAsString();
		assertEquals(before, RecombineTokens.recombineTokens(pc).getTokenTagTupleAsString());
	}

	@Test
	public void lexerMetadata() {
		ChemicalChunkerLexer lexer = new ChemicalChunkerLexer(new ANTLRInputStream("DT The NN mixture VBD was"));
		assertEquals("ChemicalChunker.g4", lexer.getGrammarFileName());
		assertEquals(145, lexer.getRuleNames().length);
		assertEquals(Arrays.asList("T__0", "T__1", "T__2", "T__3", "T__4"),
				Arrays.asList(lexer.getRuleNames()).subList(0, 5));
		assertEquals(6, lexer.getAllTokens().size());
	}

	@Test
	public void parserBuildsExpectedTree() {
		ChemicalChunkerParser parser = new ChemicalChunkerParser(new CommonTokenStream(
				new ChemicalChunkerLexer(new ANTLRInputStream("DT The NN mixture VBD was VBN stirred STOP ."))));
		assertEquals("ChemicalChunker.g4", parser.getGrammarFileName());
		assertEquals(274, parser.getRuleNames().length);
		assertEquals("(document (sentence (sentenceStructure (nounphrase (nounphraseStructure (nounphraseStructure2 (dt DT The) (nounphraseContent (noun (nounStructure (nn NN mixture))))))) (verbphrase (verbphraseStructure (otherVerb (vbd VBD was)) (otherVerbStructure (otherVerb (vbn VBN stirred)))))) (stop STOP .)))",
				parser.document().toStringTree(parser));
	}

	@Test
	public void extractStringValueFromTaggedDocument() {
		Document doc = Utils.runChemicalTagger("The mixture was stirred .");
		assertNotNull(doc);
		assertEquals("The mixture was stirred . ", ExtractFromXML.getStringValue(doc.getRootElement(), " "));
		assertTrue(doc.toXML().length() > 0);
	}
}
