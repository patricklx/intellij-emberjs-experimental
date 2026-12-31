package com.emberjs.gts

import com.intellij.formatting.FormattingContext
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class JsBlockWrapperTest : BasePlatformTestCase() {

    private fun collectBlocks(block: JsBlockWrapper): List<JsBlockWrapper> =
        listOf(block) + block.subBlocks.flatMap { collectBlocks(it) }

    // https://github.com/patricklx/intellij-emberjs-experimental/issues/413
    fun testBlocksWithoutAstNodeExposeTheirTextRange() {
        val file = myFixture.configureByText(GjsFileType.INSTANCE, """
            export default class Foo extends Component {
              a = 1;

              <template>
                <div>{{this.a}}</div>
              </template>
            }
        """.trimIndent())

        val model = GtsFormattingModelBuilder().createModel(FormattingContext.create(file, CodeStyleSettings.getDefaults()))
        val blocks = collectBlocks(model.rootBlock as JsBlockWrapper).filter { it.node is SimpleAstNode }

        assertNotEmpty(blocks)
        blocks.forEach {
            assertEquals(it.block.textRange, it.node.textRange)
            assertEquals(it.block.textRange.startOffset, it.node.startOffset)
            assertEquals(it.block.textRange.length, it.node.textLength)
        }
    }

    // https://github.com/patricklx/intellij-emberjs-experimental/issues/413
    fun testEnterOnEmptyLineInsideTemplate() {
        myFixture.configureByText(GjsFileType.INSTANCE, """
            |export default class Foo extends Component {
            |  a = 1;
            |
            |  <template>
            |    <div>{{this.a}}</div>
            |<caret>
            |    <span></span>
            |  </template>
            |}
        """.trimMargin())

        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_ENTER)

        assertEquals("""
            |export default class Foo extends Component {
            |  a = 1;
            |
            |  <template>
            |    <div>{{this.a}}</div>
            |
            |
            |    <span></span>
            |  </template>
            |}
        """.trimMargin(), myFixture.editor.document.text.lines().joinToString("\n") { it.trimEnd() })
    }
}
