package ui.components

import domain.model.PasswordType
import java.awt.Component
import javax.swing.DefaultListCellRenderer
import javax.swing.JList

class PasswordTypeListCellRenderer : DefaultListCellRenderer() {
    override fun getListCellRendererComponent(
        list: JList<*>?,
        value: Any?,
        index: Int,
        isSelected: Boolean,
        cellHasFocus: Boolean,
    ): Component {
        val displayText = (value as? PasswordType)?.description ?: value?.toString().orEmpty()
        return super.getListCellRendererComponent(list, displayText, index, isSelected, cellHasFocus)
    }
}
