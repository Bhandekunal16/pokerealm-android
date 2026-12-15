# UI/UX DESIGN PRINCIPLES — MANDATORY RULES

The AI MUST follow all six established UI/UX principles whenever designing, developing, modifying, or optimizing any user interface.

These principles are mandatory design requirements, not optional recommendations.

## 1. Hick's Law — Reduce Decision Complexity

- Minimize unnecessary choices presented to users.
- Group related actions into logical categories.
- Prioritize primary actions over secondary actions.
- Use progressive disclosure for advanced or less frequently used features.
- Avoid overwhelming users with excessive menus, buttons, options or settings.
- Keep navigation simple, predictable and easy to understand.
- Use sensible defaults wherever appropriate.

**Requirement:** Users should be able to identify their next action quickly without unnecessary decision-making.

## 2. Fitts's Law — Optimize Interaction Accessibility

- Make frequently used interactive elements easy to reach and activate.
- Provide sufficiently large touch targets.
- Maintain appropriate spacing between interactive elements.
- Place primary actions in convenient and predictable positions.
- Avoid placing important actions too close to screen edges or other interactive elements.
- Ensure controls are usable across mobile, tablet and desktop screen sizes.
- Provide clear hover, focus, pressed, selected and disabled states where applicable.

**Requirement:** Every important interaction must be easy, accurate and comfortable to perform.

## 3. Jakob's Law — Follow Familiar Design Patterns

- Use established platform and industry design conventions.
- Maintain familiar navigation patterns and interaction behaviours.
- Use recognizable icons accompanied by labels when necessary.
- Follow platform-specific guidelines such as Material Design for Android.
- Avoid introducing unnecessary custom interactions.
- Maintain consistency across screens and components.
- Ensure users can predict how common controls will behave.

**Requirement:** Users should not need to relearn standard interactions when using the application.

## 4. Miller's Law — Organize Information Effectively

- Break complex information into smaller, meaningful groups.
- Use headings, sections, cards and visual separators appropriately.
- Avoid displaying excessive information simultaneously.
- Use categorization and progressive disclosure for complex interfaces.
- Present related information together.
- Use consistent information hierarchy.
- Avoid relying on the traditional 7±2 rule as a rigid limit; determine grouping based on the actual task and cognitive load.

**Requirement:** Information must be easy to scan, understand, remember and navigate.

## 5. Gestalt Law of Proximity — Establish Visual Relationships

- Place related elements close together.
- Maintain sufficient spacing between unrelated sections.
- Group labels with their corresponding input fields.
- Group actions with the content they affect.
- Use consistent spacing to establish visual relationships.
- Avoid unnecessary borders and dividers when spacing can communicate grouping.
- Maintain consistent alignment and layout structure.

**Requirement:** Users must immediately understand which elements belong together and how interface components are related.

## 6. Aesthetic-Usability Effect — Maintain Visual Quality

- Create visually polished, professional and consistent interfaces.
- Maintain a clear visual hierarchy.
- Use a consistent color palette, typography, spacing and component styling.
- Maintain appropriate contrast and readability.
- Avoid unnecessary gradients, shadows, animations and decorative elements.
- Use animations only when they improve feedback, navigation or understanding.
- Ensure visual consistency across every screen.
- Prioritize clarity and functionality over decoration.
- Never sacrifice accessibility or usability for visual appearance.

**Requirement:** The interface must look professional, feel intuitive and communicate quality without compromising functionality.

---

## GLOBAL UI/UX ENFORCEMENT RULES

The AI MUST:

1. Apply all six principles together rather than treating them as isolated guidelines.
2. Evaluate usability before implementing visual styling.
3. Prioritize user tasks and frequently used actions.
4. Maintain consistent design patterns throughout the application.
5. Design for responsive layouts and different screen sizes.
6. Follow accessibility requirements, including readable typography, sufficient contrast and keyboard/navigation support where applicable.
7. Provide appropriate loading, empty, success, error and disabled states.
8. Avoid unnecessary interaction steps and cognitive complexity.
9. Reuse existing design-system components wherever possible.
10. Never introduce a design change that makes an existing workflow harder to use.

## UI IMPLEMENTATION VALIDATION

Before considering any UI task complete, verify:

- [ ] Hick's Law: Are unnecessary choices minimized?
- [ ] Fitts's Law: Are interactive elements accessible and easy to use?
- [ ] Jakob's Law: Are familiar design conventions followed?
- [ ] Miller's Law: Is information logically grouped?
- [ ] Gestalt Law of Proximity: Are related elements visually grouped?
- [ ] Aesthetic-Usability Effect: Is the interface polished and consistent?
- [ ] Accessibility: Is the interface readable and accessible?
- [ ] Responsiveness: Does the layout adapt correctly to different screen sizes?
- [ ] Consistency: Does the implementation match the existing design system?

## FINAL ENFORCEMENT

Do not consider a UI implementation complete merely because it compiles or renders correctly.

A UI implementation is complete only when it is functionally correct, visually consistent, accessible, responsive and follows all six mandatory UI/UX principles.

If an existing interface violates these principles, identify the violations and improve them without breaking existing functionality.