package br.com.sf.json2json.transformer.deep.validation

import br.com.sf.json2json.core.transformer.model.PathMapping
import br.com.sf.json2json.core.transformer.model.SourceTransform
import br.com.sf.json2json.transformer.deep.support.DeepBankFixture.ACCOUNTS
import br.com.sf.json2json.transformer.deep.support.DeepTransformationTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Specs the library must refuse, at spec time or when running them. */
@DisplayName("Spec validation with deep paths")
class SpecValidationTest : DeepTransformationTest() {

    private val feePath = "$.bank.regions[0].feeRate"

    @Test
    fun `rejects a target with more wildcards than its source`() {
        assertRejected {
            transform(PathMapping("$.bank.regions[*].countries[*].code", "$.r[*].c[*].x[*].code"))
        }
    }

    @Test
    fun `rejects a wildcard target when the source is a single definite value`() {
        assertRejected { transform(PathMapping("$.bank.name", "$.names[*]")) }
    }

    @Test
    fun `rejects a transform that has both a constant and a sourcePath`() {
        assertRejected {
            transform(
                PathMapping(
                    "$ACCOUNTS.balance",
                    "$.x[*]",
                    additionalTransform = op("ADD", constant = 1, sourcePath = feePath),
                ),
            )
        }
    }

    @Test
    fun `rejects a transform that has a sourcePath but no operator`() {
        assertRejected {
            transform(
                PathMapping(
                    "$ACCOUNTS.balance",
                    "$.x[*]",
                    additionalTransform = SourceTransform(sourcePath = feePath),
                ),
            )
        }
    }
}
