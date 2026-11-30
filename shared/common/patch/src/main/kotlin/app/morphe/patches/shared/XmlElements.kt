package app.morphe.patches.shared

import app.reseam.patch.XmlElement
import org.w3c.dom.Element

/** This element and every element below it, in document order. */
fun XmlElement.descendants(): Sequence<XmlElement> =
    sequenceOf(this) + children.asSequence().flatMap { it.descendants() }

/** The element children, reading [Element.getChildNodes] once: Android's DOM copies the child list on every call. */
fun Element.childElements(): List<Element> =
    childNodes.let { nodes -> List(nodes.length, nodes::item) }.filterIsInstance<Element>()
