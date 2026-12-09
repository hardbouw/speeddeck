#!/usr/bin/env swift
// Draws the launcher icon as a square 96 × 96 PNG for the About section's app grid
// (rounded at display time, not in the file). Same shape as ic_launcher_foreground.xml.
// Usage: scripts/make-icon.swift android/app/src/main/res/drawable-nodpi/app_speeddeck.png
import AppKit

let size = 96
let context = CGContext(
    data: nil, width: size, height: size, bitsPerComponent: 8, bytesPerRow: 0,
    space: CGColorSpace(name: CGColorSpace.sRGB)!,
    bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
)!
context.setFillColor(CGColor(red: 0, green: 0, blue: 0, alpha: 1))
context.fill(CGRect(x: 0, y: 0, width: size, height: size))

// A launcher shows the middle 72 of the icon's 108 units.
context.translateBy(x: 0, y: CGFloat(size))
context.scaleBy(x: CGFloat(size) / 72, y: -CGFloat(size) / 72)
context.translateBy(x: -18, y: -18)
context.setLineCap(.round)

context.setStrokeColor(CGColor(srgbRed: 0x46 / 255.0, green: 0xD3 / 255.0, blue: 0xE6 / 255.0, alpha: 1))
context.setLineWidth(7)
context.addArc(center: CGPoint(x: 54, y: 56), radius: 26, startAngle: .pi * 0.75, endAngle: .pi * 0.25, clockwise: false)
context.strokePath()

context.setStrokeColor(CGColor(red: 1, green: 1, blue: 1, alpha: 1))
context.setLineWidth(5)
context.move(to: CGPoint(x: 54, y: 56))
context.addLine(to: CGPoint(x: 67, y: 43))
context.strokePath()
context.setFillColor(CGColor(red: 1, green: 1, blue: 1, alpha: 1))
context.fillEllipse(in: CGRect(x: 48, y: 50, width: 12, height: 12))

let png = NSBitmapImageRep(cgImage: context.makeImage()!).representation(using: .png, properties: [:])!
try! png.write(to: URL(fileURLWithPath: CommandLine.arguments[1]))
